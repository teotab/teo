package com.teo.vocal.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.teo.vocal.dsp.FFT
import com.teo.vocal.dsp.YinDetector
import com.teo.vocal.model.Harmonic
import com.teo.vocal.model.PitchResult
import com.teo.vocal.music.NoteMapper
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Captures audio from the microphone and emits [PitchResult] via [onResult].
 *
 * Call [start] to begin analysis on a background thread, [stop] to release resources.
 */
class VocalAnalyzer(private val onResult: (PitchResult) -> Unit) {

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val FFT_SIZE = 4096          // ~93 ms window; freq resolution = 10.8 Hz
        private const val NUM_HARMONICS = 8
        private const val SILENCE_THRESHOLD = 0.01f  // RMS below this → silence
    }

    private val yin = YinDetector(SAMPLE_RATE.toFloat(), threshold = 0.15f)

    @Volatile private var running = false
    private var thread: Thread? = null
    private var audioRecord: AudioRecord? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread(::captureLoop, "VocalAnalyzer").also { it.start() }
    }

    fun stop() {
        running = false
        audioRecord?.stop()
        thread?.join(500)
        audioRecord?.release()
        audioRecord = null
        thread = null
    }

    private fun captureLoop() {
        val minBufSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufSize = max(minBufSize, FFT_SIZE * 2)

        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufSize
        )

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return
        }

        audioRecord = record
        record.startRecording()

        val shortBuf = ShortArray(FFT_SIZE)
        val floatBuf = FloatArray(FFT_SIZE)

        while (running) {
            val read = record.read(shortBuf, 0, FFT_SIZE)
            if (read <= 0) continue

            // Convert to float in [-1, 1]
            for (i in 0 until read) floatBuf[i] = shortBuf[i] / 32768f

            // RMS energy gate
            var rms = 0f
            for (s in floatBuf) rms += s * s
            rms = sqrt(rms / floatBuf.size)

            if (rms < SILENCE_THRESHOLD) {
                onResult(PitchResult.Silence)
                continue
            }

            // YIN: detect fundamental frequency
            val f0 = yin.detect(floatBuf)
            if (f0 <= 0f) {
                onResult(PitchResult.Silence)
                continue
            }

            // FFT: get magnitude spectrum for harmonic amplitudes
            val fftReal = floatBuf.copyOf()
            FFT.applyHanning(fftReal)
            val fftImag = FloatArray(FFT_SIZE)
            FFT.compute(fftReal, fftImag)
            val spectrum = FFT.magnitudeSpectrum(fftReal, fftImag)

            val binHz = SAMPLE_RATE.toFloat() / FFT_SIZE

            // Read amplitude at each harmonic bin
            val fundamentalMag = magnitudeAt(spectrum, f0, binHz)
            val refDb = if (fundamentalMag > 0f) 20f * log10(fundamentalMag) else 0f

            val harmonics = (1..NUM_HARMONICS).map { k ->
                val freq = f0 * k
                val mag = magnitudeAt(spectrum, freq, binHz)
                val db = if (mag > 0f) 20f * log10(mag) - refDb else -60f
                val (noteName, cents) = NoteMapper.frequencyToNote(freq)
                Harmonic(k, freq, noteName, cents, db)
            }

            val (noteName, cents) = NoteMapper.frequencyToNote(f0)
            onResult(PitchResult.Detected(f0, noteName, cents, harmonics))
        }

        record.stop()
        record.release()
    }

    /** Interpolated magnitude at [freqHz] using the nearest bin and its neighbours. */
    private fun magnitudeAt(spectrum: FloatArray, freqHz: Float, binHz: Float): Float {
        val bin = (freqHz / binHz).toInt().coerceIn(0, spectrum.size - 1)
        return if (bin in 1 until spectrum.size - 1) {
            (spectrum[bin - 1] + spectrum[bin] * 2f + spectrum[bin + 1]) / 4f
        } else {
            spectrum[bin]
        }
    }
}
