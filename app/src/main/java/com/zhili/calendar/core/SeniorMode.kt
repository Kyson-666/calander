package com.zhili.calendar.core

/**
 * 长辈模式三档字号。纯数据与纯函数，不依赖 Android 类，可独立单测。
 * - 标准 1.0×；大字 1.2×；特大 1.4×。
 * - 旧版布尔偏好 `senior=true` 迁移为「大字」；`false` 或未设置迁移为「标准」。
 */
enum class SeniorLevel(
    val code: String,
    val label: String,
    val scale: Double
) {
    STANDARD("std", "标准", 1.0),
    LARGE("large", "大字", 1.2),
    XLARGE("xlarge", "特大", 1.4);

    companion object {
        /** 按偏好字符串取档位；无法识别（含 null / 空串）回落标准。 */
        fun fromCode(code: String?): SeniorLevel =
            values().firstOrNull { it.code == code } ?: STANDARD

        /**
         * 旧偏好迁移：旧 `senior=true` → 大字；`false` 或未设置（null）→ 标准。
         */
        fun migrate(legacySenior: Boolean?): SeniorLevel =
            if (legacySenior == true) LARGE else STANDARD
    }
}

/** 档位对应的字号倍率（1.0 / 1.2 / 1.4）。纯函数。 */
fun fontScaleFor(level: SeniorLevel): Double = level.scale

/** 偏好字符串 ↔ 档位互转：档位 → 偏好字符串。 */
fun codeFor(level: SeniorLevel): String = level.code

/** 设置行副标题文案：「当前：标准/大字/特大 · 放大界面文字与控件」。 */
fun seniorSubtitle(level: SeniorLevel): String =
    "当前：${level.label} · 放大界面文字与控件"
