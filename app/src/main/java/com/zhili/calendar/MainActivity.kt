package com.zhili.calendar

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.data.HolidayUpdater
import com.zhili.calendar.ui.ZhiLiApp

class MainActivity : ComponentActivity() {
    private val tabRequest = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        val prefs = AppPrefs(applicationContext)
        HolidayUpdater.schedulePeriodic(applicationContext)
        setContent { ZhiLiApp(prefs, tabRequest) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        val tab = i?.getStringExtra("tab")
        if (!tab.isNullOrEmpty()) {
            val sub = i.getStringExtra("sub") ?: ""
            // 编码为 "$tab|$sub|$nonce"；sub 为空时仍为 "$tab||$nonce"，旧解析 substringBefore("|") 仍可取到 tab
            tabRequest.value = "$tab|$sub|${System.nanoTime()}"
        }
    }

    companion object {
        /** 供小组件 / 通知使用的唤起入口，点击后直达对应 Tab（无子页） */
        fun launchIntent(ctx: Context, tab: String): PendingIntent = launchIntent(ctx, tab, "")

        /** 带子页参数的唤起入口：sub 为目标子页标识（如纪念日组件传 "anniversary"），空串表示仅 Tab */
        fun launchIntent(ctx: Context, tab: String, sub: String): PendingIntent {
            val i = Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("tab", tab)
                .putExtra("sub", sub)
            val req = "$tab|$sub"
            return PendingIntent.getActivity(
                ctx, 7000 + (req.hashCode() and 0x3FF), i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}