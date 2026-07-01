package com.echolens.app.data.repository

import com.echolens.app.domain.repository.AudioRepository
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioRepositoryImpl @Inject constructor() : AudioRepository {

    override suspend fun saveBufferAsWav(chunks: List<ByteArray>, outputPath: String): Boolean {
        return runCatching {
            val totalPcmBytes = chunks.sumOf { it.size }
            FileOutputStream(File(outputPath)).use { fos ->
                fos.write(buildWavHeader(totalPcmBytes))
                chunks.forEach { fos.write(it) }
            }
            true
        }.getOrDefault(false)
    }

    override fun buildWavHeader(dataSize: Int, sampleRate: Int): ByteArray {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val totalDataLen = dataSize + 36

        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            // RIFF chunk
            put("RIFF".toByteArray())
            putInt(totalDataLen)
            put("WAVE".toByteArray())
            // fmt sub-chunk
            put("fmt ".toByteArray())
            putInt(16)                          // PCM sub-chunk size
            putShort(1)                         // PCM format
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            // data sub-chunk
            put("data".toByteArray())
            putInt(dataSize)
        }.array()
    }
}
