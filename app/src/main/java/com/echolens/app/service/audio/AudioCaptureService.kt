package com.echolens.app.service.audio

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.echolens.app.EchoLensApp
import com.echolens.app.R
import com.echolens.app.data.datasource.LocationDataSource
import com.echolens.app.data.preferences.AppPreferences
import com.echolens.app.domain.model.Echo
import com.echolens.app.domain.model.EchoCategory
import com.echolens.app.domain.repository.AudioRepository
import com.echolens.app.domain.usecase.SaveEchoUseCase
import com.echolens.app.service.capture.CameraXCaptureHelper
import com.echolens.app.service.receiver.CaptureActionReceiver
import com.echolens.app.service.transcription.TranscriptionEngine
import com.echolens.app.ui.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@AndroidEntryPoint
class AudioCaptureService : Service() {

    @Inject lateinit var captureEventBus: CaptureEventBus
    @Inject lateinit var audioRepository: AudioRepository
    @Inject lateinit var saveEchoUseCase: SaveEchoUseCase
    @Inject lateinit var locationDataSource: LocationDataSource
    @Inject lateinit var cameraHelper: CameraXCaptureHelper
    @Inject lateinit var transcriptionEngine: TranscriptionEngine
    @Inject lateinit var appPreferences: AppPreferences

    private val buffer = CircularAudioBuffer()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var isCapturing = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildNotification())
        startRecording()
        listenForTriggers()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        scope.cancel()
    }

    private fun startRecording() {
        val sampleRate = 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        val chunkSize = minBufferSize * 4

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            channelConfig,
            audioFormat,
            chunkSize * 2
        )

        audioRecord?.startRecording()

        recordingJob = scope.launch {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO)
            val chunk = ByteArray(chunkSize)
            while (isActive) {
                val read = audioRecord?.read(chunk, 0, chunkSize) ?: -1
                if (read > 0) {
                    buffer.write(chunk.copyOf(read))
                }
            }
        }
    }

    private fun listenForTriggers() {
        scope.launch {
            captureEventBus.events.collect { triggerCapture() }
        }
    }

    private fun triggerCapture() {
        if (isCapturing) return
        scope.launch {
            isCapturing = true
            vibrate()
            try {
                val timestamp = System.currentTimeMillis()
                val echoDir = File(filesDir, "echoes/$timestamp").also { it.mkdirs() }

                val audioPath = File(echoDir, "audio.wav").absolutePath
                val chunks = buffer.drainToList()
                audioRepository.saveBufferAsWav(chunks, audioPath)

                val photoPath = cameraHelper.capturePhoto(echoDir)

                val location = locationDataSource.getCurrentLocation()
                val (lat, lng) = location ?: Pair(0.0, 0.0)
                val address = if (location != null) locationDataSource.reverseGeocode(lat, lng) else "Unknown location"

                val autoTranscribe = appPreferences.autoTranscribe.first()

                val echo = Echo(
                    audioFilePath = audioPath,
                    photoFilePath = photoPath,
                    timestamp = timestamp,
                    latitude = lat,
                    longitude = lng,
                    address = address,
                    title = "Echo at $address",
                    category = EchoCategory.GENERAL
                )

                val echoId = saveEchoUseCase(echo)

                if (autoTranscribe) {
                    transcriptionEngine.enqueue(echoId, audioPath)
                }

                updateNotification("Echo saved ✓")
            } finally {
                isCapturing = false
            }
        }
    }

    private fun vibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 80, 40, 80), -1)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = getSystemService(VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 80, 40, 80), -1))
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val openAppPending = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val captureIntent = Intent(this, CaptureActionReceiver::class.java).apply {
            action = "com.echolens.app.ACTION_CAPTURE"
        }
        val capturePending = PendingIntent.getBroadcast(
            this, 1, captureIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, EchoLensApp.CHANNEL_CAPTURE)
            .setSmallIcon(R.drawable.ic_microphone)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_listening))
            .setContentIntent(openAppPending)
            .addAction(R.drawable.ic_microphone, getString(R.string.capture_now), capturePending)
            .setOngoing(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun updateNotification(text: String) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        val notification = NotificationCompat.Builder(this, EchoLensApp.CHANNEL_CAPTURE)
            .setSmallIcon(R.drawable.ic_microphone)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .build()
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val NOTIFICATION_ID = 1001
    }
}
