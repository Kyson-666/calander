package com.zhili.calendar.remind

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.zhili.calendar.MainActivity
import com.zhili.calendar.R
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.Digest
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.data.AppPrefs
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 每日宜忌早报的本地提醒层：独立于 [Reminders] 的 24 条计划。
 *
 * 调度约定：
 * - 独立 action：[Digest.ACTION_DIGEST]；独立广播 Receiver [DigestReceiver]；
 * - 独立闹钟 requestCode：[REQUEST_CODE_ALARM]；独立点击 PendingIntent requestCode：[REQUEST_CODE_TAP]；
 * - 独立通知 id：[Digest.NOTIFY_ID]；复用既有通知渠道 [Reminders.CHANNEL_ID]；
 * - 每天 08:00（本地时区）触发，触发后自续排下一次；开机 / 时区 / 时间变化由 [BootReceiver] 重排。
 *
 * 本类只提供状态与调度 API，开关的 toast 与预览交互由「我的」页负责。
 */
object DigestScheduler {

    /** 闹钟广播 PendingIntent requestCode（与 Reminders 4100+、widget 7000+hash 区分）。 */
    const val REQUEST_CODE_ALARM: Int = 7401

    /** 通知点击跳转 PendingIntent requestCode（独立编号段，避免覆盖其它 PendingIntent）。 */
    const val REQUEST_CODE_TAP: Int = 7402

    // ---------- 状态 API（供 Mine 页调用） ----------

    fun isEnabled(ctx: Context): Boolean = AppPrefs(ctx).digestOn

    /** 开启：落偏好并排下一次 08:00 闹钟。 */
    fun enable(ctx: Context) {
        AppPrefs(ctx).digestOn = true
        reschedule(ctx)
    }

    /** 关闭：落偏好，并取消闹钟与未读通知。 */
    fun disable(ctx: Context) {
        AppPrefs(ctx).digestOn = false
        cancel(ctx)
    }

    /** 重排：开机 / 时区 / 时间变化后调用；未开启时只清理残留闹钟。 */
    fun reschedule(ctx: Context) {
        if (!AppPrefs(ctx).digestOn) {
            cancel(ctx)
            return
        }
        scheduleNext(ctx)
    }

    /** 取消闹钟与通知（不改偏好）。 */
    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            ctx, REQUEST_CODE_ALARM, alarmIntent(ctx),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
        NotificationManagerCompat.from(ctx).cancel(Digest.NOTIFY_ID)
    }

    /** 立即展示一次今日早报通知预览（供 UI 开启后调用；不改变闹钟与偏好状态）。 */
    fun previewNow(ctx: Context) = notifyDigest(ctx)

    // ---------- 内部调度 ----------

    private fun alarmIntent(ctx: Context): Intent =
        Intent(ctx, DigestReceiver::class.java).setAction(Digest.ACTION_DIGEST)

    private fun alarmPendingIntent(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, REQUEST_CODE_ALARM, alarmIntent(ctx),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** 点击通知：打开 MainActivity 并弹出今日 DayDetail（tab=calendar, sub=detail）。 */
    private fun tapPendingIntent(ctx: Context): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("tab", "calendar")
            .putExtra("sub", "detail")
        return PendingIntent.getActivity(
            ctx, REQUEST_CODE_TAP, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleNext(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = Digest.nextTrigger(Instant.now(), ZoneId.systemDefault())
        val atMillis = trigger.toInstant().toEpochMilli()
        val pi = alarmPendingIntent(ctx)
        try {
            // setAndAllowWhileIdle 为非精确闹钟，Doze 下不要求精确闹钟权限；
            // 若系统限制（如国产 ROM 后台限制）抛出 SecurityException，降级为普通 set，不崩溃。
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        } catch (_: SecurityException) {
            fallbackSet(am, atMillis, pi)
        } catch (_: Exception) {
            fallbackSet(am, atMillis, pi)
        }
    }

    private fun fallbackSet(am: AlarmManager, atMillis: Long, pi: PendingIntent) {
        try {
            am.set(AlarmManager.RTC_WAKEUP, atMillis, pi)
        } catch (_: Exception) {
            // 静默失败：下次开机 / 时间变化时由 BootReceiver 重排
        }
    }

    /** 触发入口（Receiver 回调）：发通知并自续排下一次 08:00。 */
    internal fun fire(ctx: Context) {
        notifyDigest(ctx)
        reschedule(ctx)
    }

    private fun notifyDigest(ctx: Context) {
        if (!Reminders.canNotify(ctx)) return
        Reminders.ensureChannel(ctx)
        val todayKey = Dates.key(LocalDate.now())
        val day = LunarEngine.day(todayKey)
        val title = Digest.title(day)
        val text = Digest.body(day)
        val n = NotificationCompat.Builder(ctx, Reminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_zhili)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tapPendingIntent(ctx))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(Digest.NOTIFY_ID, n)
        } catch (_: SecurityException) {
            // 用户未授予通知权限时静默跳过
        }
    }
}

/** 早报广播接收器：独立 action，不响应 Reminders 的提醒广播。 */
class DigestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Digest.ACTION_DIGEST) return
        DigestScheduler.fire(context.applicationContext)
    }
}
