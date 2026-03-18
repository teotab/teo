package com.teo.vocal.dsp

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * YIN pitch detection algorithm.
 * Reference: de Cheveigné & Kawahara (2002), "YIN, a fundamental frequency estimator for speech and music".
 *
 * @param sampleRate  audio sample rate in Hz
 * @param threshold   confidence threshold (0.10–0.20 is typical; lower = more strict)
 */
class YinDetector(private val sampleRate: Float, private val threshold: Float = 0.15f) {

    /**
     * Detect the fundamental frequency in [buffer].
     * @return frequency in Hz, or -1f if no pitch detected (silence / unvoiced).
     */
    fun detect(buffer: FloatArray): Float {
        val n = buffer.size
        val halfN = n / 2

        val diff = FloatArray(halfN)

        // Step 1 & 2: difference function d(tau)
        for (tau in 1 until halfN) {
            var sum = 0.0
            for (i in 0 until halfN) {
                val delta = buffer[i].toDouble() - buffer[i + tau].toDouble()
                sum += delta * delta
            }
            diff[tau] = sum.toFloat()
        }

        // Step 3: cumulative mean normalized difference function
        val cmndf = FloatArray(halfN)
        cmndf[0] = 1f
        var runningSum = 0f
        for (tau in 1 until halfN) {
            runningSum += diff[tau]
            cmndf[tau] = if (runningSum == 0f) 1f else diff[tau] * tau / runningSum
        }

        // Step 4: absolute threshold — find first local minimum below threshold
        var tau = 2
        while (tau < halfN - 1) {
            if (cmndf[tau] < threshold) {
                // Find the local minimum in this dip
                while (tau + 1 < halfN && cmndf[tau + 1] < cmndf[tau]) {
                    tau++
                }
                break
            }
            tau++
        }

        if (tau >= halfN - 1 || cmndf[tau] >= threshold) {
            return -1f  // no pitch found
        }

        // Step 5: parabolic interpolation for sub-sample accuracy
        val betterTau = if (tau in 1 until halfN - 1) {
            val s0 = cmndf[tau - 1]
            val s1 = cmndf[tau]
            val s2 = cmndf[tau + 1]
            val denom = 2f * (2f * s1 - s2 - s0)
            if (abs(denom) > 1e-6f) tau + (s2 - s0) / denom else tau.toFloat()
        } else {
            tau.toFloat()
        }

        return if (betterTau <= 0f) -1f else sampleRate / betterTau
    }
}
