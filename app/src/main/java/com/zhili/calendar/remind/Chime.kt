package com.zhili.calendar.remind

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

/** 时辰提示音：默认关闭，仅在应用前台跨入新时辰时轻响一声。 */
object Chime {
    fun play(ctx: Context) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
            Handler(Looper.getMainLooper()).postDelayed({
                try { tg.release() } catch (_: Exception) {}
            }, 500)
        } catch (_: Exception) {
        }
    }
}