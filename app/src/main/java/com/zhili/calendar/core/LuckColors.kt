package com.zhili.calendar.core

/** 吉 / 凶语义色：独立于主题 accent / holiday，跨主题保持「青绿=吉、朱红=凶」。 */
object LuckColors {
    const val GOOD_DARK = "4FD1A5"   // #4FD1A5 青玉绿
    const val BAD_DARK = "FF7A6B"    // #FF7A6B 珊瑚朱红
    const val GOOD_LIGHT = "0B7A5B"  // #0B7A5B 深青绿
    const val BAD_LIGHT = "C0392B"   // #C0392B 朱砂红

    fun goodHex(light: Boolean): String = if (light) GOOD_LIGHT else GOOD_DARK
    fun badHex(light: Boolean): String = if (light) BAD_LIGHT else BAD_DARK
}
