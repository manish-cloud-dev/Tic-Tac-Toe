package com.example.kidtactoe

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator

enum class GameSound(val resName: String) {
    POP("pop"),
    BONK("bonk"),
    WIN_CHIME("win_chime"),
    DRAW_SOUND("draw_sound"),
    RESET_WHOOSH("reset_whoosh")
}

/**
 * Low-latency sound effect manager backed by Android's SoundPool.
 * Dynamically resolves res/raw/ assets so the project compiles cleanly even
 * before audio files are added, falling back to ToneGenerator cues.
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

    private val toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 70)
    }.getOrNull()

    private val soundMap = mutableMapOf<GameSound, Int>()
    private val loadedSounds = mutableSetOf<Int>()

    var isMuted: Boolean = false

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSounds.add(sampleId)
            }
        }

        // Dynamically resolve R.raw.<name> so builds succeed without raw files present
        GameSound.entries.forEach { sound ->
            loadByName(context, sound)
        }
    }

    @SuppressLint("DiscouragedApi")
    private fun loadByName(context: Context, sound: GameSound) {
        val resId = context.resources.getIdentifier(
            sound.resName,
            "raw",
            context.packageName
        )
        if (resId != 0) {
            val sampleId = soundPool.load(context, resId, 1)
            if (sampleId != 0) {
                soundMap[sound] = sampleId
            }
        }
    }

    fun play(sound: GameSound) {
        if (isMuted) return

        val sampleId = soundMap[sound]
        if (sampleId != null && sampleId in loadedSounds) {
            soundPool.play(sampleId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else {
            playFallbackTone(sound)
        }
    }

    private fun playFallbackTone(sound: GameSound) {
        val tone = when (sound) {
            GameSound.POP -> ToneGenerator.TONE_PROP_BEEP
            GameSound.BONK -> ToneGenerator.TONE_PROP_NACK
            GameSound.WIN_CHIME -> ToneGenerator.TONE_PROP_ACK
            GameSound.DRAW_SOUND -> ToneGenerator.TONE_PROP_BEEP2
            GameSound.RESET_WHOOSH -> ToneGenerator.TONE_PROP_PROMPT
        }
        toneGenerator?.startTone(tone, 120)
    }

    fun release() {
        loadedSounds.clear()
        soundMap.clear()
        soundPool.release()
        toneGenerator?.release()
    }
}
