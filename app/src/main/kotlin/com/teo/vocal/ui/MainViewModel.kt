package com.teo.vocal.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.teo.vocal.audio.VocalAnalyzer
import com.teo.vocal.model.PitchResult

class MainViewModel : ViewModel() {

    private val _pitchResult = MutableLiveData<PitchResult>(PitchResult.Silence)
    val pitchResult: LiveData<PitchResult> = _pitchResult

    private var analyzer: VocalAnalyzer? = null

    fun startListening() {
        if (analyzer != null) return
        analyzer = VocalAnalyzer { result ->
            _pitchResult.postValue(result)
        }.also { it.start() }
    }

    fun stopListening() {
        analyzer?.stop()
        analyzer = null
    }

    override fun onCleared() {
        stopListening()
    }
}
