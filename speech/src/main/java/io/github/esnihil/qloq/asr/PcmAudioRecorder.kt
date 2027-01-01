package io.github.esnihil.qloq.asr

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean

internal interface PcmAudioSource {
    val bufferSizeBytes: Int
    fun startRecording()
    fun read(buffer: ByteArray, offset: Int, size: Int): Int
    fun stop()
    fun release()
}

private class AndroidPcmAudioSource(
    sampleRate: Int,
) : PcmAudioSource {
    private val minBufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    )

    override val bufferSizeBytes: Int = minBufferSize
        .coerceAtLeast(sampleRate / 10 * 2)
        .coerceAtLeast(4096)

    @SuppressLint("MissingPermission")
    private val audioRecord = AudioRecord(
        MediaRecorder.AudioSource.VOICE_COMMUNICATION,
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
        bufferSizeBytes * 2
    )

    private val released = AtomicBoolean(false)

    init {
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            release()
            throw IllegalStateException("Failed to initialize AudioRecord")
        }
    }

    override fun startRecording() = audioRecord.startRecording()

    override fun read(buffer: ByteArray, offset: Int, size: Int): Int = audioRecord.read(buffer, offset, size)

    override fun stop() {
        if (!released.get()) {
            runCatching { audioRecord.stop() }
        }
    }

    override fun release() {
        if (released.compareAndSet(false, true)) {
            runCatching { audioRecord.release() }
        }
    }
}

/**
 * Lightweight, bounded PCM16 mono recorder that emits normalized waveform amplitudes
 * and returns a RIFF/WAVE payload on [stop].
 */
class PcmAudioRecorder internal constructor(
    private val sampleRate: Int,
    private val maxDurationSeconds: Int,
    private val scope: CoroutineScope,
    private val hasPermission: () -> Boolean,
    private val audioSourceFactory: (sampleRate: Int) -> PcmAudioSource,
    private val ownsScope: Boolean = false,
) {
    constructor(
        context: Context,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        maxDurationSeconds: Int = DEFAULT_MAX_DURATION_SECONDS,
        scope: CoroutineScope? = null,
    ) : this(
        sampleRate = sampleRate,
        maxDurationSeconds = maxDurationSeconds,
        scope = scope ?: CoroutineScope(SupervisorJob() + Dispatchers.IO),
        hasPermission = {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        },
        audioSourceFactory = { rate -> AndroidPcmAudioSource(rate) },
        ownsScope = scope == null,
    )

    private val bytesPerSecond: Int = sampleRate * BYTES_PER_SAMPLE
    internal val minPcmBytes: Int = (bytesPerSecond.toLong() * MIN_DURATION_MS / 1000L).toInt()
    internal val maxPcmBytes: Int = bytesPerSecond * maxDurationSeconds.coerceAtLeast(1)

    private val _amplitudes = MutableStateFlow<List<Float>>(emptyList())
    val amplitudes: StateFlow<List<Float>> = _amplitudes.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val bufferLock = Any()
    private var pcmBuffer = ByteArrayOutputStream()
    private var captureJob: Job? = null
    private var activeSource: PcmAudioSource? = null
    private val capturing = AtomicBoolean(false)

    @Volatile private var sessionId = 0L

    /**
     * Starts capturing 16-bit mono PCM audio. Returns `false` if permission is missing,
     * capture is already running, or [AudioRecord] fails to initialize.
     */
    fun start(
        onAmplitude: ((Float) -> Unit)? = null,
        onMaxDurationReached: (() -> Unit)? = null,
        onError: ((Throwable) -> Unit)? = null,
    ): Boolean {
        if (!capturing.compareAndSet(false, true)) return false
        if (!scope.isActive) {
            capturing.set(false)
            onError?.invoke(IllegalStateException("PcmAudioRecorder has been released"))
            return false
        }
        if (!hasPermission()) {
            capturing.set(false)
            onError?.invoke(SecurityException("Microphone permission is required"))
            return false
        }

        val source = try {
            audioSourceFactory(sampleRate)
        } catch (e: Exception) {
            capturing.set(false)
            onError?.invoke(e)
            return false
        }

        val activeSession = ++sessionId
        try {
            synchronized(bufferLock) {
                pcmBuffer = ByteArrayOutputStream()
            }
            _amplitudes.value = emptyList()
            activeSource = source
            _isRecording.value = true

            captureJob = scope.launch(Dispatchers.IO) {
                var hitMaxDuration = false
                try {
                    source.startRecording()
                    val readBuffer = ByteArray(source.bufferSizeBytes)
                    while (isActive && capturing.get() && activeSession == sessionId) {
                        val read = source.read(readBuffer, 0, readBuffer.size)
                        if (read > 0) {
                            if (!capturing.get() || activeSession != sessionId) break
                            val bytesAccepted = appendPcm(readBuffer, read)
                            if (bytesAccepted > 0) {
                                val amplitude = calculateRmsAmplitude(readBuffer, bytesAccepted)
                                _amplitudes.update { it.appendAmplitude(amplitude) }
                                onAmplitude?.invoke(amplitude)
                            }
                            if (bufferedSize() >= maxPcmBytes) {
                                hitMaxDuration = true
                                capturing.set(false)
                                break
                            }
                        } else if (read < 0) {
                            throw IllegalStateException("AudioRecord read error: $read")
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (activeSession == sessionId && capturing.get()) {
                        onError?.invoke(e)
                    }
                } finally {
                    val shouldNotifyMax = hitMaxDuration && activeSession == sessionId
                    capturing.set(false)
                    source.stop()
                    source.release()
                    if (activeSource === source) {
                        activeSource = null
                    }
                    if (activeSession == sessionId) {
                        _isRecording.value = false
                    }
                    if (shouldNotifyMax) {
                        onMaxDurationReached?.invoke()
                    }
                }
            }
        } catch (e: Exception) {
            if (activeSource === source) {
                activeSource = null
            }
            runCatching { source.release() }
            _isRecording.value = false
            capturing.set(false)
            onError?.invoke(e)
            return false
        }
        return true
    }

    /**
     * Stops capture, releases the underlying [AudioRecord], and returns the captured audio wrapped
     * as a WAV byte array, or `null` if shorter than 250ms (8,000 bytes at 16 kHz).
     */
    fun stop(): ByteArray? {
        sessionId++
        capturing.set(false)
        val source = activeSource
        activeSource = null
        source?.stop()
        captureJob?.cancel()
        captureJob = null
        source?.release()

        val pcmBytes = synchronized(bufferLock) {
            pcmBuffer.toByteArray().also { pcmBuffer = ByteArrayOutputStream() }
        }
        _isRecording.value = false
        _amplitudes.value = emptyList()

        return if (pcmBytes.size < minPcmBytes) {
            null
        } else {
            pcm16ToWav(pcm = pcmBytes, sampleRate = sampleRate, channels = 1, bitsPerSample = 16)
        }
    }

    /**
     * Aborts capture immediately, releases the underlying [AudioRecord], and discards all buffered audio.
     */
    fun cancel() {
        sessionId++
        capturing.set(false)
        val source = activeSource
        activeSource = null
        source?.stop()
        captureJob?.cancel()
        captureJob = null
        source?.release()

        synchronized(bufferLock) {
            pcmBuffer = ByteArrayOutputStream()
        }
        _isRecording.value = false
        _amplitudes.value = emptyList()
    }

    /**
     * Aborts capture immediately, releases the underlying [AudioRecord], discards buffered audio,
     * and cancels the internally owned coroutine scope if one was not supplied by the caller.
     */
    fun release() {
        cancel()
        if (ownsScope) {
            scope.cancel()
        }
    }

    private fun appendPcm(data: ByteArray, length: Int): Int = synchronized(bufferLock) {
        val remaining = (maxPcmBytes - pcmBuffer.size()).coerceAtLeast(0)
        val count = length.coerceAtMost(remaining)
        if (count > 0) {
            pcmBuffer.write(data, 0, count)
        }
        count
    }

    private fun bufferedSize(): Int = synchronized(bufferLock) { pcmBuffer.size() }

    companion object {
        const val DEFAULT_SAMPLE_RATE = 16_000
        const val DEFAULT_MAX_DURATION_SECONDS = 120
        private const val MIN_DURATION_MS = 250L
        private const val BYTES_PER_SAMPLE = 2
    }
}
