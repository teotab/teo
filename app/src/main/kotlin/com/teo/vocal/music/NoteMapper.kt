package com.teo.vocal.music

import kotlin.math.*

object NoteMapper {

    private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    /**
     * Convert a frequency in Hz to a note name + octave string and cents deviation.
     * Returns Pair("A4", 0) for 440 Hz.
     */
    fun frequencyToNote(hz: Float): Pair<String, Int> {
        if (hz <= 0f) return Pair("—", 0)
        // MIDI note number (floating point)
        val midiFloat = 12.0 * log2(hz / 440.0) + 69.0
        val midiNote = midiFloat.roundToInt().coerceIn(0, 127)
        val cents = ((midiFloat - midiNote) * 100.0).roundToInt()
        val octave = midiNote / 12 - 1
        val name = NOTE_NAMES[midiNote % 12]
        return Pair("$name$octave", cents)
    }

    private fun Double.roundToInt() = Math.round(this).toInt()
}
