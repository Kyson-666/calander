package com.zhili.calendar.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zhili.calendar.core.SeniorLevel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 长辈模式三档偏好的持久化与旧布尔偏好迁移（Robolectric 层）：
 * 新键缺失时由 [SeniorLevel.migrate] 迁移；写入档位时同步回写旧布尔键，保证旧版本读取一致。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SeniorPrefsTest {

    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun default_legacyFalse_migratesToStandard() {
        val prefs = AppPrefs(ctx)
        assertEquals(false, prefs.senior)
        assertEquals(SeniorLevel.STANDARD.code, prefs.seniorLevelCode)
    }

    @Test
    fun legacyTrue_migratesToLarge() {
        val prefs = AppPrefs(ctx)
        prefs.senior = true
        assertEquals(SeniorLevel.LARGE.code, AppPrefs(ctx).seniorLevelCode)
    }

    @Test
    fun levelCode_persistsAndMirrorsLegacyBoolean() {
        val prefs = AppPrefs(ctx)
        prefs.seniorLevelCode = SeniorLevel.XLARGE.code
        val again = AppPrefs(ctx)
        assertEquals(SeniorLevel.XLARGE.code, again.seniorLevelCode)
        assertEquals(false, again.senior)

        prefs.seniorLevelCode = SeniorLevel.LARGE.code
        assertEquals(true, AppPrefs(ctx).senior)

        prefs.seniorLevelCode = SeniorLevel.STANDARD.code
        assertEquals(false, AppPrefs(ctx).senior)
    }
}
