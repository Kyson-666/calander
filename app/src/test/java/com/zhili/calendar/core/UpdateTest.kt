package com.zhili.calendar.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {
    private val sampleJson = """
        {
          "tag_name": "v1.4.0",
          "name": "知历 v1.4.0",
          "body": "## 更新内容\n\n- 新增版本更新检测\n- 支持下载安装\n",
          "html_url": "https://github.com/Kyson-666/calander/releases/tag/v1.4.0",
          "published_at": "2026-12-20T08:00:00Z",
          "draft": false,
          "prerelease": false,
          "assets": [
            {
              "name": "zhili-v1.4.0.apk",
              "browser_download_url": "https://github.com/Kyson-666/calander/releases/download/v1.4.0/zhili-v1.4.0.apk",
              "size": 6275020,
              "digest": "sha256:abcdef"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun compareVersions_ordersSemverAndMissingSegments() {
        assertTrue(Update.compareVersions("1.4.0", "1.3.1") > 0)
        assertTrue(Update.compareVersions("v1.10.0", "1.9.9") > 0)
        assertEquals(0, Update.compareVersions("1.4", "1.4.0"))
        assertEquals(0, Update.compareVersions("v1.3.1", "1.3.1"))
        assertTrue(Update.compareVersions("1.3.0", "1.3.1") < 0)
    }

    @Test
    fun isNewer_handlesEqualOlderNewer() {
        assertTrue(Update.isNewer("v1.4.0", "1.3.1"))
        assertFalse(Update.isNewer("1.3.1", "1.3.1"))
        assertFalse(Update.isNewer("1.3.0", "1.3.1"))
        assertFalse(Update.isNewer("", "1.3.1"))
    }

    @Test
    fun normalizeVersion_stripsPrefixAndSuffix() {
        assertEquals("1.4.0", Update.normalizeVersion("v1.4.0"))
        assertEquals("2.0", Update.normalizeVersion("V2.0"))
        assertEquals("1.4.0", Update.normalizeVersion("1.4.0-beta.1"))
        assertEquals("", Update.normalizeVersion("abc"))
    }

    @Test
    fun tagFromReleaseUrl_extractsTag() {
        assertEquals("v1.4.0", Update.tagFromReleaseUrl("https://github.com/Kyson-666/calander/releases/tag/v1.4.0"))
        assertEquals("v1.4.0", Update.tagFromReleaseUrl("https://github.com/Kyson-666/calander/releases/tag/v1.4.0?x=1"))
        assertEquals("", Update.tagFromReleaseUrl("https://github.com/Kyson-666/calander/releases"))
    }

    @Test
    fun parseRelease_returnsUpdateInfoWithApkAsset() {
        val info = Update.parseRelease(sampleJson, "1.3.1")
        assertNotNull(info)
        info!!
        assertEquals("1.4.0", info.version)
        assertEquals("v1.4.0", info.tag)
        assertEquals("知历 v1.4.0", info.title)
        assertEquals("https://github.com/Kyson-666/calander/releases/download/v1.4.0/zhili-v1.4.0.apk", info.apkUrl)
        assertEquals(6275020L, info.apkSize)
        assertEquals("sha256:abcdef", info.digest)
        assertEquals("https://github.com/Kyson-666/calander/releases/tag/v1.4.0", info.releaseUrl)
        assertEquals("更新内容\n\n- 新增版本更新检测\n- 支持下载安装", Update.cleanNotes(info.notes))
    }

    @Test
    fun parseRelease_returnsNullWhenSameOrOlder() {
        assertNull(Update.parseRelease(sampleJson, "1.4.0"))
        assertNull(Update.parseRelease(sampleJson, "2.0.0"))
    }

    @Test
    fun parseRelease_ignoresDraftAndPrerelease() {
        val draft = sampleJson.replace("\"draft\": false", "\"draft\": true")
        val pre = sampleJson.replace("\"prerelease\": false", "\"prerelease\": true")
        assertNull(Update.parseRelease(draft, "1.3.1"))
        assertNull(Update.parseRelease(pre, "1.3.1"))
    }

    @Test
    fun parseRelease_fallsBackToConventionApkUrlWhenNoAssets() {
        val noAssets = """
            { "tag_name": "v1.4.1", "name": "", "body": "", "assets": [] }
        """.trimIndent()
        val info = Update.parseRelease(noAssets, "1.4.0")
        assertNotNull(info)
        assertEquals("1.4.1", info!!.version)
        assertEquals("https://github.com/Kyson-666/calander/releases/download/v1.4.1/zhili-v1.4.1.apk", info.apkUrl)
        assertEquals("v1.4.1", info.title)
        assertEquals("https://github.com/Kyson-666/calander/releases/tag/v1.4.1", info.releaseUrl)
    }

    @Test
    fun parseRelease_handlesInvalidJson() {
        assertNull(Update.parseRelease("not json", "1.3.1"))
        assertNull(Update.parseRelease("{}", "1.3.1"))
        assertNull(Update.parseRelease("{\"tag_name\":\"\"}", "1.3.1"))
    }

    @Test
    fun formatSize_formatsBytes() {
        assertEquals("6.0 MB", Update.formatSize(6275020L))
        assertEquals("1 KB", Update.formatSize(1024L))
        assertEquals("512 KB", Update.formatSize(512 * 1024L))
        assertEquals("大小未知", Update.formatSize(0L))
    }
}