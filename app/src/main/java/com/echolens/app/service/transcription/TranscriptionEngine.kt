package com.echolens.app.service.transcription

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.annotation.RequiresApi
import com.echolens.app.domain.usecase.UpdateTranscriptionUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class TranscriptionJob(val echoId: Long, val audioPath: String)

private const val TAG = "TranscriptionEngine"

@Singleton
class TranscriptionEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val updateTranscriptionUseCase: UpdateTranscriptionUseCase
) {
    private val jobChannel = Channel<TranscriptionJob>(Channel.UNLIMITED)
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    init {
        scope.launch {
            for (job in jobChannel) processJob(job)
        }
    }

    fun enqueue(echoId: Long, audioPath: String) {
        Log.d(TAG, "enqueue: echoId=$echoId path=$audioPath")
        jobChannel.trySend(TranscriptionJob(echoId, audioPath))
    }

    private suspend fun processJob(job: TranscriptionJob) {
        Log.d(TAG, "processJob START: echoId=${job.echoId} path=${job.audioPath}")

        val recognitionAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        Log.d(TAG, "processJob: isRecognitionAvailable=$recognitionAvailable")
        if (!recognitionAvailable) {
            Log.e(TAG, "processJob ABORT: SpeechRecognizer not available on this device/config")
            return
        }

        val file = File(job.audioPath)
        Log.d(TAG, "processJob: file.exists=${file.exists()} file.length=${file.length()}")
        if (!file.exists() || file.length() < 44) {
            Log.e(TAG, "processJob ABORT: audio file missing or too small")
            return
        }

        Log.d(TAG, "processJob: API level=${Build.VERSION.SDK_INT} (need ${Build.VERSION_CODES.TIRAMISU} for EXTRA_AUDIO_SOURCE)")

        val result = withTimeoutOrNull(120_000) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                recognizeFromFile(job.audioPath)
            } else {
                Log.e(TAG, "processJob: API < 33, EXTRA_AUDIO_SOURCE not available — returning null")
                null
            }
        }

        Log.d(TAG, "processJob: recognizer result=${result?.take(100) ?: "<null or blank>"}")

        if (!result.isNullOrBlank()) {
            val title = result.lines().firstOrNull()?.take(50)?.let { "\"$it\"" } ?: ""
            Log.d(TAG, "processJob: calling updateTranscriptionUseCase echoId=${job.echoId} title=$title")
            updateTranscriptionUseCase(job.echoId, result, title)
            Log.d(TAG, "processJob: updateTranscriptionUseCase DONE")
        } else {
            // Mark as attempted-but-failed so the UI shows "could not transcribe"
            // instead of staying on "transcribing…" indefinitely.
            Log.w(TAG, "processJob: no result — marking echo as transcription-failed")
            updateTranscriptionUseCase(job.echoId, "", "")
        }
    }

    // API 33+: pass the WAV file directly to the speech recognizer via a pipe.
    // We strip the 44-byte WAV header and feed raw PCM so the recognizer gets the
    // correct audio format without needing the microphone at all.
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun recognizeFromFile(audioPath: String): String? =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val pipe = ParcelFileDescriptor.createPipe()
                val readFd = pipe[0]
                val writeFd = pipe[1]

                // On-device recognizer supports EXTRA_AUDIO_SOURCE without needing the mic.
                // The cloud recognizer (createSpeechRecognizer) ignores EXTRA_AUDIO_SOURCE and
                // tries to use the mic → ERROR_NETWORK because AudioRecord owns it.
                val recognizer = if (SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                    Log.d(TAG, "recognizeFromFile: using on-device recognizer")
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else {
                    Log.w(TAG, "recognizeFromFile: on-device not available, falling back to cloud recognizer")
                    SpeechRecognizer.createSpeechRecognizer(context)
                }

                // Track the best partial result as a fallback in case onResults returns null
                var bestPartial: String? = null

                // Stream PCM data (skip 44-byte WAV header) into the write end of the pipe.
                // After all audio is written, call stopListening() on the main thread so the
                // on-device recognizer finalizes its result instead of waiting for more audio.
                var writeJob: Job? = null
                writeJob = scope.launch(Dispatchers.IO) {
                    runCatching {
                        ParcelFileDescriptor.AutoCloseOutputStream(writeFd).use { out ->
                            File(audioPath).inputStream().use { input ->
                                input.skip(44L)
                                // Throttle to real-time: 16kHz × 2 bytes = 32000 B/s.
                                // Each 3200-byte chunk covers 100ms of audio; delay 100ms
                                // between writes so the recognizer's VAD sees a normal
                                // real-time stream rather than 15× fast-forward noise.
                                val chunkMs = 100L
                                val chunkBytes = (16000 * 2 * chunkMs / 1000).toInt() // 3200
                                val buf = ByteArray(chunkBytes)
                                var read: Int
                                while (input.read(buf).also { read = it } > 0) {
                                    out.write(buf, 0, read)
                                    out.flush()
                                    delay(chunkMs)
                                }
                            }
                        }
                    }.onFailure {
                        runCatching { writeFd.closeWithError(it.message ?: "write error") }
                    }
                    // Signal end of audio on the main thread — forces the recognizer to finalize
                    withContext(Dispatchers.Main) {
                        Log.d(TAG, "recognizeFromFile: pipe write done, calling stopListening to flush result")
                        runCatching { recognizer.stopListening() }
                    }
                }

                fun cleanup() {
                    writeJob?.cancel()
                    runCatching { recognizer.destroy() }
                    runCatching { readFd.close() }
                }

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        Log.d(TAG, "recognizer: onReadyForSpeech")
                    }

                    override fun onBeginningOfSpeech() {
                        Log.d(TAG, "recognizer: onBeginningOfSpeech")
                    }

                    override fun onEndOfSpeech() {
                        Log.d(TAG, "recognizer: onEndOfSpeech")
                    }

                    override fun onResults(results: Bundle?) {
                        val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val finalText = list?.firstOrNull()
                        // Fall back to best partial when final result is null/empty
                        val text = if (!finalText.isNullOrBlank()) finalText else bestPartial
                        Log.d(TAG, "recognizer: onResults finalText=$finalText bestPartial=$bestPartial -> using='${text?.take(100)}'")
                        cleanup()
                        if (cont.isActive) cont.resume(text)
                    }

                    override fun onError(error: Int) {
                        // Error codes: 1=NETWORK_TIMEOUT 2=NETWORK 3=AUDIO 4=SERVER 5=CLIENT
                        // 6=SPEECH_TIMEOUT 7=NO_MATCH 8=RECOGNIZER_BUSY 9=INSUFFICIENT_PERMISSIONS
                        // 13=LANGUAGE_NOT_SUPPORTED 14=SERVER_DISCONNECTED
                        Log.e(TAG, "recognizer: onError code=$error bestPartial=$bestPartial")
                        val fallback = bestPartial
                        cleanup()
                        if (cont.isActive) cont.resume(fallback)
                    }

                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        Log.d(TAG, "recognizer: onPartialResults partial=$partial")
                        // Keep the longest partial — it tends to be the most complete
                        if (!partial.isNullOrBlank() && (bestPartial == null || partial.length > bestPartial!!.length)) {
                            bestPartial = partial
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readFd)
                    putExtra(
                        RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING,
                        AudioFormat.ENCODING_PCM_16BIT
                    )
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16000)
                }

                recognizer.startListening(intent)

                cont.invokeOnCancellation { cleanup() }
            }
        }
}
