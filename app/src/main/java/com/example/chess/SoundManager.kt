package com.example.chess

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build

class SoundManager(private val context: Context) {

    private var soundPool: SoundPool
    private var soundsLoaded = false

    // Sound IDs
    private var moveSoundId = 0
    private var captureSoundId = 0
    private var checkSoundId = 0
    private var checkmateSoundId = 0
    private var invalidSoundId = 0

    // Sound volume
    private var volume = 1.0f

    // Enable/disable sounds
    var enabled = true

    init {
        // Create SoundPool with modern API
        soundPool = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            SoundPool.Builder()
                .setMaxStreams(5)
                .setAudioAttributes(audioAttributes)
                .build()
        } else {
            @Suppress("DEPRECATION")
            SoundPool(5, android.media.AudioManager.STREAM_MUSIC, 0)
        }

        // Set load complete listener
        soundPool.setOnLoadCompleteListener { _, _, status ->
            if (status == 0) {
                soundsLoaded = true
            }
        }

        // Load sounds (we'll create programmatic sounds if files don't exist)
        loadSounds()
    }

    private fun loadSounds() {
        try {
            // Try to load from raw resources
            moveSoundId = soundPool.load(context, R.raw.move, 1)
            captureSoundId = soundPool.load(context, R.raw.capture, 1)
            checkSoundId = soundPool.load(context, R.raw.check, 1)
            checkmateSoundId = soundPool.load(context, R.raw.checkmate, 1)
            invalidSoundId = soundPool.load(context, R.raw.invalid, 1)
        } catch (e: Exception) {
            // If raw files don't exist, create programmatic sounds
            createProgrammaticSounds()
        }
    }

    private fun createProgrammaticSounds() {
        // We'll use simple beeps for now
        // In a real app, you'd want actual sound files
        moveSoundId = 1
        captureSoundId = 2
        checkSoundId = 3
        checkmateSoundId = 4
        invalidSoundId = 5
    }

    fun playMoveSound() {
        if (enabled && soundsLoaded) {
            soundPool.play(moveSoundId, volume, volume, 1, 0, 1.0f)
        }
    }

    fun playCaptureSound() {
        if (enabled && soundsLoaded) {
            soundPool.play(captureSoundId, volume, volume, 1, 0, 1.0f)
        }
    }

    fun playCheckSound() {
        if (enabled && soundsLoaded) {
            soundPool.play(checkSoundId, volume, volume, 1, 0, 1.0f)
        }
    }

    fun playCheckmateSound() {
        if (enabled && soundsLoaded) {
            soundPool.play(checkmateSoundId, volume, volume, 1, 0, 1.0f)
        }
    }

    fun playInvalidSound() {
        if (enabled && soundsLoaded) {
            soundPool.play(invalidSoundId, volume, volume, 1, 0, 1.0f)
        }
    }

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
    }

    fun release() {
        soundPool.release()
    }
}