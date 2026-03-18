package com.teo.vocal

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.teo.vocal.databinding.ActivityMainBinding
import com.teo.vocal.model.PitchResult
import com.teo.vocal.ui.MainViewModel
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

    private val requestPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                viewModel.startListening()
            } else {
                Toast.makeText(this, getString(R.string.permission_denied), Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.pitchResult.observe(this, ::render)

        checkAndRequestPermission()
    }

    override fun onResume() {
        super.onResume()
        if (hasMicPermission()) viewModel.startListening()
    }

    override fun onPause() {
        super.onPause()
        viewModel.stopListening()
    }

    private fun checkAndRequestPermission() {
        if (hasMicPermission()) {
            viewModel.startListening()
        } else {
            requestPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    private fun render(result: PitchResult) {
        when (result) {
            is PitchResult.Silence -> {
                binding.tvNote.text = getString(R.string.waiting)
                binding.tvNote.setTextColor(getColor(R.color.silence_text))
                binding.tvCents.text = ""
                binding.tvFrequency.text = getString(R.string.silence)
                binding.harmonicBarView.setHarmonics(emptyList())
            }

            is PitchResult.Detected -> {
                binding.tvNote.text = result.noteName
                binding.tvNote.setTextColor(getColor(R.color.note_text))

                val centsStr = when {
                    abs(result.cents) < 2 -> "♩"
                    result.cents > 0 -> "+${result.cents}¢"
                    else -> "${result.cents}¢"
                }
                binding.tvCents.text = centsStr

                binding.tvFrequency.text = "%.1f Hz".format(result.fundamentalHz)
                binding.harmonicBarView.setHarmonics(result.harmonics)
            }
        }
    }
}
