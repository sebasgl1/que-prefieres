package io.github.sebasgl1.queprefieres

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

enum class Fx(val res: Int) {
    REVELAR(R.raw.s_revelar), DIANA(R.raw.s_diana), BIEN(R.raw.s_bien), CERO(R.raw.s_cero),
    BLOQUEAR(R.raw.s_bloquear), VICTORIA(R.raw.s_victoria),
}

/** Efectos de sonido cortos. */
class SoundFx(ctx: Context) {
    var enabled = true
    private val pool = SoundPool.Builder().setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val ids = Fx.entries.associateWith { pool.load(ctx, it.res, 1) }

    fun play(fx: Fx, volume: Float = 0.9f) {
        if (!enabled) return
        ids[fx]?.let { pool.play(it, volume, volume, 1, 0, 1f) }
    }

    fun release() = pool.release()
}
