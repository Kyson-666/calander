package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SeniorModeTest {

    @Test
    fun scaleMapping() {
        assertEquals(1.0, fontScaleFor(SeniorLevel.STANDARD), 1e-9)
        assertEquals(1.2, fontScaleFor(SeniorLevel.LARGE), 1e-9)
        assertEquals(1.4, fontScaleFor(SeniorLevel.XLARGE), 1e-9)
    }

    @Test
    fun codeLevelRoundTrip() {
        assertEquals(SeniorLevel.STANDARD, SeniorLevel.fromCode("std"))
        assertEquals(SeniorLevel.LARGE, SeniorLevel.fromCode("large"))
        assertEquals(SeniorLevel.XLARGE, SeniorLevel.fromCode("xlarge"))
        // 无法识别（含 null / 空串 / 未知值）回落标准
        assertEquals(SeniorLevel.STANDARD, SeniorLevel.fromCode(null))
        assertEquals(SeniorLevel.STANDARD, SeniorLevel.fromCode(""))
        assertEquals(SeniorLevel.STANDARD, SeniorLevel.fromCode("unknown"))
        assertEquals("std", codeFor(SeniorLevel.STANDARD))
        assertEquals("large", codeFor(SeniorLevel.LARGE))
        assertEquals("xlarge", codeFor(SeniorLevel.XLARGE))
    }

    @Test
    fun legacyMigration() {
        assertEquals(SeniorLevel.LARGE, SeniorLevel.migrate(true))
        assertEquals(SeniorLevel.STANDARD, SeniorLevel.migrate(false))
        assertEquals(SeniorLevel.STANDARD, SeniorLevel.migrate(null))
    }

    @Test
    fun labelAndSubtitle() {
        assertEquals("标准", SeniorLevel.STANDARD.label)
        assertEquals("大字", SeniorLevel.LARGE.label)
        assertEquals("特大", SeniorLevel.XLARGE.label)
        assertEquals("当前：标准 · 放大界面文字与控件", seniorSubtitle(SeniorLevel.STANDARD))
        assertEquals("当前：大字 · 放大界面文字与控件", seniorSubtitle(SeniorLevel.LARGE))
        assertEquals("当前：特大 · 放大界面文字与控件", seniorSubtitle(SeniorLevel.XLARGE))
    }
}
