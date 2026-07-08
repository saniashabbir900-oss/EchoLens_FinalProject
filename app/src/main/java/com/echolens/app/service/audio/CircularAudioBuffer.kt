package com.echolens.app.service.audio

class CircularAudioBuffer(
    private val maxDurationMs: Int = 30_000,
    private val sampleRate: Int = 16_000
) {
    // 16-bit PCM mono: bytes = durationMs/1000 * sampleRate * 2 bytes/sample
    private val maxBytes: Long = (maxDurationMs / 1000L) * sampleRate * 2L

    private val chunks = ArrayDeque<ByteArray>()
    private var totalBytes = 0L

    @Synchronized
    fun write(chunk: ByteArray) {
        chunks.addLast(chunk.copyOf())
        totalBytes += chunk.size
        while (totalBytes > maxBytes && chunks.isNotEmpty()) {
            totalBytes -= chunks.removeFirst().size
        }
    }

    @Synchronized
    fun drainToList(): List<ByteArray> = chunks.toList()

    @Synchronized
    fun clear() {
        chunks.clear()
        totalBytes = 0
    }

    val approximateDurationMs: Long
        @Synchronized get() = if (totalBytes == 0L) 0L
        else totalBytes * 1000L / (sampleRate * 2L)
}
