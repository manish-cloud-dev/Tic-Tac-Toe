package com.example.kidtactoe

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

enum class GameSound {
    POP,
    BONK,
    WIN_CHIME,
    DRAW_SOUND,
    RESET_WHOOSH
}

/**
 * Low-latency sound effect manager backed by Android's SoundPool.
 * Uses AudioAttributes.USAGE_GAME and safely handles missing raw files during setup.
 */
class SoundManager(context: Context) {

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(5)
        .setAudioAttributes(audioAttributes)
        .build()

    private val soundMap = mutableMapOf<GameSound, Int>()
    private val loadedSounds = mutableSetOf<Int>()

    var isMuted: Boolean = false

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSounds.add(sampleId)
            }
        }

        // Load placeholder audio resources from res/raw/
        // Add pop.ogg/wav, bonk.ogg/wav, win_chime.ogg/wav, draw_sound.ogg/wav, reset_whoosh.ogg/wav
        loadSafe(context, GameSound.POP, R.raw.pop)
        loadSafe(context, GameSound.BONK, R.raw.bonk)
        loadSafe(context, GameSound.WIN_CHIME, R.raw.win_chime)
        loadSafe(context, GameSound.DRAW_SOUND, R.raw.draw_sound)
        loadSafe(context, GameSound.RESET_WHOOSH, R.raw.reset_whoosh)
    }

    private fun loadSafe(context: Context, sound: GameSound, resId: Int) {
        runCatching {
            val id = soundPool.load(context, resId, 1)
            if (id != 0) {
                soundMap[sound] = id
            }
        }
    }

    fun play(sound: GameSound) {
        if (isMuted) return
        val sampleId = soundMap[sound] ?: return
        if (sampleId in loadedSounds) {
            soundPool.play(sampleId, 1.0f, 1.0f, 1, 0, 1.0f)
        }
    }

    fun release() {
        loadedSounds.clear()
        soundMap.clear()
        soundPool.release()
    }
}
