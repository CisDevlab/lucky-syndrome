package app.luckysyndrome.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import app.luckysyndrome.R

/** Original synthesized cues (assets/audio). Plays only when the user turned sound on. */
class SoundPlayer(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val loaded = mutableSetOf<Int>()
    private val ids: Map<Int, Int> = listOf(R.raw.fortune_chime, R.raw.lotus_bell, R.raw.treasury_reveal)
        .associateWith { res -> pool.load(context, res, 1) }

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) synchronized(loaded) { loaded += sampleId } }
    }

    fun play(rawRes: Int) {
        val id = ids[rawRes] ?: return
        if (synchronized(loaded) { id in loaded }) pool.play(id, 0.8f, 0.8f, 1, 0, 1f)
    }
}
