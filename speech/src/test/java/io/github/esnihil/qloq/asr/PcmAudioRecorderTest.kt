package io.github.esnihil.qloq.asr

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class PcmAudioRecorderTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `pcm16ToWav writes valid header sizes and preserves payload`() {
        val pcm = ByteArray(16_000) { (it % 127).toByte() }
        val wav = pcm16ToWav(pcm, sampleRate = 16_000, channels = 1, bitsPerSample = 16)

        assertEquals(44 + pcm.size, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))

        val header = ByteBuffer.wrap(wav, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(36 + pcm.size, header.getInt(4))
        assertEquals(16, header.getInt(16))
        assertEquals(1.toShort(), header.getShort(20)) // PCM format
        assertEquals(1.toShort(), header.getShort(22)) // mono
        assertEquals(16_000, header.getInt(24)) // sample rate
        assertEquals(32_000, header.getInt(28)) // byte rate
        assertEquals(2.toShort(), header.getShort(32)) // block align
        assertEquals(16.toShort(), header.getShort(34)) // bits per sample
        assertEquals(pcm.size, header.getInt(40)) // data chunk size
        assertArrayEquals(pcm, wav.copyOfRange(44, wav.size))
    }

    @Test
    fun `stop returns null when captured audio is shorter than 8000 bytes`() {
        val appended = CountDownLatch(1)
        val source = FakePcmAudioSource(chunks = listOf(ByteArray(4_000) { 1 }))
        val recorder = PcmAudioRecorder(
            sampleRate = 16_000,
            maxDurationSeconds = 120,
            scope = scope,
            hasPermission = { true },
            audioSourceFactory = { source },
        )

        assertTrue(recorder.start(onAmplitude = { appended.countDown() }))
        assertTrue(appended.await(2, TimeUnit.SECONDS))

        val wav = recorder.stop()
        assertNull(wav)
        assertTrue(source.released.get())
        assertFalse(recorder.isRecording.value)
    }

    @Test
    fun `stop returns wav bytes when captured audio meets minimum threshold`() {
        val pcm = ByteArray(8_000) { (it % 64).toByte() }
        val appended = CountDownLatch(1)
        val source = FakePcmAudioSource(chunks = listOf(pcm))
        val amplitudes = mutableListOf<Float>()
        val recorder = PcmAudioRecorder(
            sampleRate = 16_000,
            maxDurationSeconds = 120,
            scope = scope,
            hasPermission = { true },
            audioSourceFactory = { source },
        )

        assertTrue(
            recorder.start(onAmplitude = {
                synchronized(amplitudes) { amplitudes.add(it) }
                appended.countDown()
            })
        )
        assertTrue(appended.await(2, TimeUnit.SECONDS))

        val wav = recorder.stop()
        assertNotNull(wav)
        assertEquals(44 + pcm.size, wav!!.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertArrayEquals(pcm, wav.copyOfRange(44, wav.size))
        assertTrue(source.released.get())
        synchronized(amplitudes) {
            assertTrue(amplitudes.isNotEmpty())
        }
    }

    @Test
    fun `cancel discards buffered audio and releases source`() {
        val appended = CountDownLatch(1)
        val source = FakePcmAudioSource(chunks = listOf(ByteArray(16_000) { 2 }))
        val recorder = PcmAudioRecorder(
            sampleRate = 16_000,
            maxDurationSeconds = 120,
            scope = scope,
            hasPermission = { true },
            audioSourceFactory = { source },
        )

        assertTrue(recorder.start(onAmplitude = { appended.countDown() }))
        assertTrue(appended.await(2, TimeUnit.SECONDS))

        recorder.cancel()
        assertTrue(source.released.get())
        assertFalse(recorder.isRecording.value)
        assertNull(recorder.stop())
    }

    @Test
    fun `max duration triggers callback and caps buffered pcm`() {
        val maxHit = CountDownLatch(1)
        val source = FakePcmAudioSource(
            chunks = listOf(ByteArray(20_000) { 3 }, ByteArray(20_000) { 4 }),
            bufferSize = 20_000,
        )
        val recorder = PcmAudioRecorder(
            sampleRate = 16_000,
            maxDurationSeconds = 1, // 32,000 bytes max
            scope = scope,
            hasPermission = { true },
            audioSourceFactory = { source },
        )

        assertTrue(recorder.start(onMaxDurationReached = { maxHit.countDown() }))
        assertTrue(maxHit.await(2, TimeUnit.SECONDS))

        val wav = recorder.stop()
        assertNotNull(wav)
        assertEquals(44 + 32_000, wav!!.size)
        assertTrue(source.released.get())
    }

    @Test
    fun `release cancels owned scope and rejects subsequent start`() {
        val ownedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val source = FakePcmAudioSource(chunks = listOf(ByteArray(16_000) { 5 }))
        val recorder = PcmAudioRecorder(
            sampleRate = 16_000,
            maxDurationSeconds = 120,
            scope = ownedScope,
            hasPermission = { true },
            audioSourceFactory = { source },
            ownsScope = true,
        )

        assertTrue(recorder.start())
        recorder.release()

        assertTrue(source.released.get())
        assertFalse(recorder.isRecording.value)
        assertFalse(ownedScope.isActive)

        var error: Throwable? = null
        assertFalse(recorder.start(onError = { error = it }))
        assertTrue(error is IllegalStateException)
    }

    @Test
    fun `release keeps caller-supplied scope active while releasing source`() {
        val source = FakePcmAudioSource(chunks = listOf(ByteArray(16_000) { 6 }))
        val recorder = PcmAudioRecorder(
            sampleRate = 16_000,
            maxDurationSeconds = 120,
            scope = scope,
            hasPermission = { true },
            audioSourceFactory = { source },
            ownsScope = false,
        )

        assertTrue(recorder.start())
        recorder.release()

        assertTrue(source.released.get())
        assertFalse(recorder.isRecording.value)
        assertTrue(scope.isActive)
    }

    @Test
    fun `concurrent start calls only start a single recording session`() {
        val threads = 8
        val startGate = CountDownLatch(1)
        val ready = CountDownLatch(threads)
        val sourceCreated = AtomicInteger(0)
        val winners = AtomicInteger(0)
        val source = FakePcmAudioSource(chunks = listOf(ByteArray(16_000) { 7 }))
        val recorder = PcmAudioRecorder(
            sampleRate = 16_000,
            maxDurationSeconds = 120,
            scope = scope,
            hasPermission = { true },
            audioSourceFactory = {
                sourceCreated.incrementAndGet()
                Thread.sleep(25)
                source
            },
        )
        val executor = Executors.newFixedThreadPool(threads)
        try {
            val done = CountDownLatch(threads)
            repeat(threads) {
                executor.submit {
                    ready.countDown()
                    startGate.await()
                    if (recorder.start()) {
                        winners.incrementAndGet()
                    }
                    done.countDown()
                }
            }
            assertTrue(ready.await(2, TimeUnit.SECONDS))
            startGate.countDown()
            assertTrue(done.await(5, TimeUnit.SECONDS))

            assertEquals(1, winners.get())
            assertEquals(1, sourceCreated.get())
            assertTrue(recorder.isRecording.value)
        } finally {
            recorder.cancel()
            executor.shutdownNow()
        }
    }

    @Test
    fun `start resets capturing state when audio source initialization fails`() {
        val attempts = AtomicInteger(0)
        val source = FakePcmAudioSource(chunks = listOf(ByteArray(16_000) { 8 }))
        val recorder = PcmAudioRecorder(
            sampleRate = 16_000,
            maxDurationSeconds = 120,
            scope = scope,
            hasPermission = { true },
            audioSourceFactory = {
                if (attempts.incrementAndGet() == 1) {
                    throw IllegalStateException("AudioRecord init failed")
                }
                source
            },
        )

        var firstError: Throwable? = null
        assertFalse(recorder.start(onError = { firstError = it }))
        assertTrue(firstError is IllegalStateException)
        assertFalse(recorder.isRecording.value)

        assertTrue(recorder.start())
        assertTrue(recorder.isRecording.value)
        recorder.cancel()
        assertTrue(source.released.get())
    }

    private class FakePcmAudioSource(
        chunks: List<ByteArray>,
        bufferSize: Int = 16_000,
    ) : PcmAudioSource {
        override val bufferSizeBytes: Int = bufferSize
        val released = AtomicBoolean(false)
        private val queue = ArrayBlockingQueue<ByteArray>(chunks.size.coerceAtLeast(1))
        private val stopped = AtomicBoolean(false)

        init {
            queue.addAll(chunks)
        }

        override fun startRecording() = Unit

        override fun read(buffer: ByteArray, offset: Int, size: Int): Int {
            while (!stopped.get() && !released.get()) {
                val chunk = queue.poll(50, TimeUnit.MILLISECONDS)
                if (chunk != null) {
                    val count = chunk.size.coerceAtMost(size)
                    System.arraycopy(chunk, 0, buffer, offset, count)
                    return count
                }
            }
            return 0
        }

        override fun stop() {
            stopped.set(true)
        }

        override fun release() {
            released.set(true)
            stopped.set(true)
        }
    }
}
