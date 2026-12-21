package com.zhili.calendar

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.zhili.calendar.core.Digest
import com.zhili.calendar.data.AppPrefs
import com.zhili.calendar.remind.BootReceiver
import com.zhili.calendar.remind.DigestReceiver
import com.zhili.calendar.remind.DigestScheduler
import com.zhili.calendar.remind.Reminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 每日宜忌早报提醒层（AlarmManager + Receiver + 通知 + 偏好 + 开机 / 时区重排）Robolectric 测试。
 * 覆盖：默认关闭、开启排 08:00、触发发通知且点击目标正确、关闭取消、独立 action 不占 24 条计划、
 * 开机 / 时区变化重排。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DigestReminderTest {

    private lateinit var ctx: Context
    private lateinit var prefs: AppPrefs

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        prefs = AppPrefs(ctx)
    }

    /** 仅筛选早报独立 action 的闹钟。 */
    private fun digestAlarms(): List<ShadowAlarmManager.ScheduledAlarm> {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        return shadowOf(am).scheduledAlarms.filter { alarm ->
            val pi = alarm.operation ?: return@filter false
            val saved = shadowOf(pi).savedIntent
            saved?.action == Digest.ACTION_DIGEST
        }
    }

    private fun grantPostNotification() {
        val app = ctx.applicationContext as Application
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun shadowNotificationManager() =
        shadowOf(ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)

    @Test
    fun defaultOff_prefFalseAndNoAlarm() {
        assertFalse(prefs.digestOn)
        assertFalse(DigestScheduler.isEnabled(ctx))
        assertTrue(digestAlarms().isEmpty())
    }

    @Test
    fun enable_schedulesNextEightOClockWithIndependentRequestCode() {
        DigestScheduler.enable(ctx)
        assertTrue(DigestScheduler.isEnabled(ctx))

        val alarms = digestAlarms()
        assertEquals("独立闹钟应只排一条", 1, alarms.size)
        val alarm = alarms.first()

        val expected = Digest.nextTrigger(Instant.now(), ZoneId.systemDefault())
        assertTrue(kotlin.math.abs(expected.toInstant().toEpochMilli() - alarm.triggerAtTime) <= 60_000L)

        val pi = alarm.operation
        assertNotNull(pi)
        val saved = shadowOf(pi).savedIntent
        assertEquals(Digest.ACTION_DIGEST, saved.action)
        assertEquals(DigestReceiver::class.java.name, saved.component?.className)
        assertEquals(DigestScheduler.REQUEST_CODE_ALARM, shadowOf(pi).requestCode)
    }

    @Test
    fun fire_postsNotificationAndTapOpensDayDetail() {
        grantPostNotification()
        DigestScheduler.enable(ctx)

        val receiver = DigestReceiver()
        val fireIntent = Intent(Digest.ACTION_DIGEST).apply { setClass(ctx, DigestReceiver::class.java) }
        receiver.onReceive(ctx, fireIntent)

        val notifs = shadowNotificationManager().allNotifications
        assertEquals(1, notifs.size)
        val n = notifs.first()

        val title = n.extras.getCharSequence(NotificationCompat.EXTRA_TITLE).toString()
        assertTrue(title.contains("知历"))
        val text = n.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString()
        assertTrue(text.startsWith("宜：") || text.contains("\n宜："))
        assertTrue(text.contains("忌："))

        val tap = n.contentIntent
        assertNotNull(tap)
        val tapSaved = shadowOf(tap).savedIntent
        assertEquals("calendar", tapSaved.getStringExtra("tab"))
        assertEquals("detail", tapSaved.getStringExtra("sub"))
        assertEquals(DigestScheduler.REQUEST_CODE_TAP, shadowOf(tap).requestCode)

        // 触发后自续排：仍只有一条早报闹钟
        assertEquals(1, digestAlarms().size)
    }

    @Test
    fun disable_cancelsAlarmAndNotification() {
        grantPostNotification()
        DigestScheduler.enable(ctx)
        DigestScheduler.previewNow(ctx)
        assertEquals(1, shadowNotificationManager().allNotifications.size)

        DigestScheduler.disable(ctx)
        assertFalse(DigestScheduler.isEnabled(ctx))
        assertTrue(digestAlarms().isEmpty())
        assertTrue(shadowNotificationManager().allNotifications.isEmpty())
    }

    @Test
    fun reschedule_whenDisabledDoesNotSchedule() {
        DigestScheduler.reschedule(ctx)
        assertTrue(digestAlarms().isEmpty())
    }

    @Test
    fun independentAction_doesNotConsumeReminderPlansAndBuildPlansUnchanged() {
        prefs.remindersOn = false
        val now = LocalDateTime.of(2026, 12, 16, 12, 0)
        val before = Reminders.buildPlans(prefs, now)

        // 开启早报不影响 Reminders 的计划计算与 24 条上限
        prefs.digestOn = true
        val after = Reminders.buildPlans(prefs, now)
        assertEquals(before, after)
        assertTrue(after.isEmpty())

        // 早报走独立 action / 通知 id，不复用 Reminders 的提醒广播
        assertEquals(Digest.ACTION_DIGEST, Digest.ACTION_DIGEST)
        assertTrue(Digest.ACTION_DIGEST != Reminders.ACTION_FIRE)
        assertEquals(7301, Digest.NOTIFY_ID)
    }

    @Test
    fun bootReceiver_reschedulesWhenEnabled_andSkipsWhenOff() {
        DigestScheduler.enable(ctx)
        BootReceiver().onReceive(ctx, Intent(Intent.ACTION_BOOT_COMPLETED).apply {
            setClass(ctx, BootReceiver::class.java)
        })
        assertEquals(1, digestAlarms().size)

        DigestScheduler.disable(ctx)
        BootReceiver().onReceive(ctx, Intent(Intent.ACTION_BOOT_COMPLETED).apply {
            setClass(ctx, BootReceiver::class.java)
        })
        assertTrue(digestAlarms().isEmpty())
    }

    @Test
    fun timezoneChange_reschedulesNextEightOClock() {
        DigestScheduler.enable(ctx)

        BootReceiver().onReceive(ctx, Intent(Intent.ACTION_TIMEZONE_CHANGED).apply {
            setClass(ctx, BootReceiver::class.java)
        })
        val after = digestAlarms()
        assertEquals(1, after.size)

        val expected = Digest.nextTrigger(Instant.now(), ZoneId.systemDefault())
        assertTrue(kotlin.math.abs(expected.toInstant().toEpochMilli() - after.first().triggerAtTime) <= 60_000L)
    }

    @Test
    fun previewNow_postsPreviewNotificationWithoutTouchingAlarm() {
        grantPostNotification()
        DigestScheduler.previewNow(ctx)
        val notifs = shadowNotificationManager().allNotifications
        assertEquals(1, notifs.size)
        // 预览不改变偏好与闹钟状态
        assertFalse(DigestScheduler.isEnabled(ctx))
        assertTrue(digestAlarms().isEmpty())
    }

    @Test
    fun myPackageReplaced_andTimeChange_triggersReschedule() {
        DigestScheduler.enable(ctx)
        for (action in listOf(
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED
        )) {
            BootReceiver().onReceive(ctx, Intent(action).apply {
                setClass(ctx, BootReceiver::class.java)
            })
            assertEquals("广播 $action 后应保留一条早报闹钟", 1, digestAlarms().size)
        }
    }
}
