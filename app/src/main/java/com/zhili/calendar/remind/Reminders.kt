package com.zhili.calendar.remind

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zhili.calendar.MainActivity
import com.zhili.calendar.R
import com.zhili.calendar.core.Anniversaries
import com.zhili.calendar.core.Dates
import com.zhili.calendar.core.Holidays
import com.zhili.calendar.core.LunarEngine
import com.zhili.calendar.data.AppPrefs
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** 本地提醒：调休上班、节气交节、农历生日与纪念日。全部用 AlarmManager 本地调度，不联网、不申请精确闹钟权限。 */
object Reminders {
    const val CHANNEL_ID = "zhili_reminders"
    const val ACTION_FIRE = "com.zhili.calendar.action.REMINDER"
    const val EXTRA_ID = "id"
    const val EXTRA_TITLE = "title"
    const val EXTRA_TEXT = "text"
    private const val BASE_REQUEST = 4100
    private const val MAX_ALARMS = 24
    private const val NOTIFY_BASE = 1000
    private const val TAP_BASE = 9000

    data class Plan(val title: String, val text: String, val at: LocalDateTime)

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(CHANNEL_ID, "知历提醒", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "调休上班、节气交节、农历生日与纪念日的本地提醒"
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun cancelAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (i in 0 until MAX_ALARMS) {
            val pi = PendingIntent.getBroadcast(
                ctx, BASE_REQUEST + i,
                Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_FIRE),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun buildPlans(prefs: AppPrefs, now: LocalDateTime): List<Plan> {
        val out = ArrayList<Plan>()
        if (!prefs.remindersOn) return out
        val today: LocalDate = now.toLocalDate()
        val todayKey = Dates.key(today)

        if (prefs.remindWork) {
            val marks = Holidays.marks(prefs.holidayYears().values)
            val workDays = marks.filterValues { it.type == "work" }.keys.sorted()
            for (k in workDays) {
                if (k < todayKey) continue
                val d = Dates.parse(k)
                if (d.year > today.year + 1) continue
                val eve = LocalDateTime.of(d.minusDays(1), LocalTime.of(20, 0))
                if (eve.isAfter(now)) out.add(Plan("调休上班提醒", "明天（${d.monthValue}月${d.dayOfMonth}日 周${Dates.weekdayCN(d)}）是调休上班日，别忘了定闹钟。", eve))
                val morning = LocalDateTime.of(d, LocalTime.of(7, 30))
                if (morning.isAfter(now)) out.add(Plan("调休上班提醒", "今天是调休上班日（${d.monthValue}月${d.dayOfMonth}日），记得按时出门。", morning))
            }
        }

        if (prefs.remindTerm) {
            var next = LunarEngine.termAround(todayKey).second
            var d = Dates.parse(next.date)
            var at = LocalDateTime.of(d, LocalTime.of(9, 0))
            if (!at.isAfter(now)) {
                next = LunarEngine.termAround(next.date).second
                d = Dates.parse(next.date)
                at = LocalDateTime.of(d, LocalTime.of(9, 0))
            }
            if (at.isAfter(now)) out.add(Plan("${next.name} · 节气", "${d.monthValue}月${d.dayOfMonth}日 ${next.time} 交${next.name}，节气转换，留意添衣与作息。", at))
        }

        if (prefs.remindAnniversary) {
            for (a in prefs.loadAnniversaries()) {
                if (!a.remind) continue
                val d = Anniversaries.next(a, today)
                val at = LocalDateTime.of(d, LocalTime.of(9, 0))
                if (at.isAfter(now)) out.add(Plan(a.title, "今天是「${a.title}」（${if (a.kind == "lunar") "农历" else "公历"} ${a.month} 月 ${a.day} 日）。", at))
            }
        }
        return out.sortedBy { it.at }.take(MAX_ALARMS)
    }

    fun reschedule(ctx: Context) {
        val prefs = AppPrefs(ctx)
        val now = LocalDateTime.now()
        cancelAll(ctx)
        val plans = buildPlans(prefs, now)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        plans.forEachIndexed { i, p ->
            val at = p.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val intent = Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_FIRE)
                .putExtra(EXTRA_ID, i).putExtra(EXTRA_TITLE, p.title).putExtra(EXTRA_TEXT, p.text)
            val pi = PendingIntent.getBroadcast(ctx, BASE_REQUEST + i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun notifyNow(ctx: Context, id: Int, title: String, text: String) {
        if (!canNotify(ctx)) return
        ensureChannel(ctx)
        val tap = PendingIntent.getActivity(
            ctx, TAP_BASE + id,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_zhili)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(NOTIFY_BASE + id, n)
        } catch (e: SecurityException) {
            // 用户未授予通知权限时静默跳过
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Reminders.ACTION_FIRE) return
        val title = intent.getStringExtra(Reminders.EXTRA_TITLE) ?: return
        val text = intent.getStringExtra(Reminders.EXTRA_TEXT) ?: ""
        val id = intent.getIntExtra(Reminders.EXTRA_ID, 0)
        Reminders.notifyNow(context, id, title, text)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Reminders.reschedule(context)
                // 早报独立重排：开启则按新时间 / 时区重算下一次 08:00，关闭时不排
                DigestScheduler.reschedule(context)
            }
        }
    }
}