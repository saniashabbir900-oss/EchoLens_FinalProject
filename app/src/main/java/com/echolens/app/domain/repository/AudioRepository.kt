package com.echolens.app.domain.repository

interface AudioRepository {
    suspend fun saveBufferAsWav(chunks: List<ByteArray>, outputPath: String): Boolean
    fun buildWavHeader(dataSize: Int, sampleRate: Int = 16_000): ByteArray
}
