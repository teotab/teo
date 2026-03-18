package com.teo.vocal.dsp

import kotlin.math.*

/**
 * Iterative Cooley-Tukey radix-2 FFT.
 * Operates in-place on separate real/imaginary arrays of length N (must be a power of 2).
 */
object FFT {

    fun compute(real: FloatArray, imag: FloatArray) {
        val n = real.size
        require(n == imag.size && n > 0 && (n and (n - 1)) == 0) {
            "FFT size must be a power of 2"
        }

        // Bit-reversal permutation
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                var tmp = real[i]; real[i] = real[j]; real[j] = tmp
                tmp = imag[i]; imag[i] = imag[j]; imag[j] = tmp
            }
        }

        // FFT butterfly stages
        var len = 2
        while (len <= n) {
            val halfLen = len / 2
            val ang = -2.0 * PI / len
            val wRe = cos(ang).toFloat()
            val wIm = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var curRe = 1f
                var curIm = 0f
                for (k in 0 until halfLen) {
                    val uRe = real[i + k]
                    val uIm = imag[i + k]
                    val vRe = real[i + k + halfLen] * curRe - imag[i + k + halfLen] * curIm
                    val vIm = real[i + k + halfLen] * curIm + imag[i + k + halfLen] * curRe
                    real[i + k] = uRe + vRe
                    imag[i + k] = uIm + vIm
                    real[i + k + halfLen] = uRe - vRe
                    imag[i + k + halfLen] = uIm - vIm
                    val newRe = curRe * wRe - curIm * wIm
                    curIm = curRe * wIm + curIm * wRe
                    curRe = newRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    /** Apply a Hanning window to a buffer in-place. */
    fun applyHanning(buffer: FloatArray) {
        val n = buffer.size
        for (i in buffer.indices) {
            val w = 0.5f * (1f - cos(2.0 * PI * i / (n - 1)).toFloat())
            buffer[i] *= w
        }
    }

    /** Compute magnitude spectrum (first N/2 bins). Returns a new FloatArray. */
    fun magnitudeSpectrum(real: FloatArray, imag: FloatArray): FloatArray {
        val half = real.size / 2
        return FloatArray(half) { i -> sqrt(real[i] * real[i] + imag[i] * imag[i]) }
    }
}
