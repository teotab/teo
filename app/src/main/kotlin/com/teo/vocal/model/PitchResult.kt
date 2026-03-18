package com.teo.vocal.model

/**
 * A single harmonic in the overtone series.
 *
 * @param number      harmonic number (1 = fundamental, 2 = 1st overtone, …)
 * @param frequency   frequency in Hz
 * @param noteName    nearest equal-tempered note name, e.g. "A4"
 * @param cents       deviation from that note in cents (−50..+50)
 * @param amplitudeDb amplitude relative to the fundamental in dB (0 dB = same as fundamental)
 */
data class Harmonic(
    val number: Int,
    val frequency: Float,
    val noteName: String,
    val cents: Int,
    val amplitudeDb: Float
)

sealed class PitchResult {
    /** No pitched sound detected (silence or noise). */
    object Silence : PitchResult()

    /**
     * A pitch was detected.
     *
     * @param fundamentalHz  fundamental frequency in Hz
     * @param noteName       nearest note name (e.g. "A4")
     * @param cents          deviation from that note (−50..+50 ¢)
     * @param harmonics      list of up to 8 harmonics, index 0 is the fundamental
     */
    data class Detected(
        val fundamentalHz: Float,
        val noteName: String,
        val cents: Int,
        val harmonics: List<Harmonic>
    ) : PitchResult()
}
