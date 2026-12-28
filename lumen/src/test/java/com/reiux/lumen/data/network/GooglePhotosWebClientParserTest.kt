package com.reiux.lumen.data.network

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GooglePhotosWebClientParserTest {

    private fun sampleVideo(thumb: String = "https://lh3.googleusercontent.com/pw/AP1Test") =
        GooglePhotosWebItem(
            mediaKey = "AF1QipVideoKey123456",
            dedupKey = "dedup123",
            thumbUrl = thumb,
            width = 1920,
            height = 1080,
            timestampMs = 1_700_000_000_000L,
            creationTimestampMs = 1_700_000_000_000L,
            durationMs = 12_500L,
            isFavorite = false,
            isArchived = false,
            isLivePhoto = false,
            geoLocationName = null,
            descriptionShort = null
        )

    @Test
    fun fastVideoStreamUrlsRespectSelectedQualityOrder() {
        val item = sampleVideo()
        assertEquals("=m22", GooglePhotosWebClient.buildFastStreamUrls(item, GPhotosVideoQuality.AUTO).first().takeLast(4))
        assertEquals("=m37", GooglePhotosWebClient.buildFastStreamUrls(item, GPhotosVideoQuality.HD_1080).first().takeLast(4))
        assertEquals("=m22", GooglePhotosWebClient.buildFastStreamUrls(item, GPhotosVideoQuality.HD_720).first().takeLast(4))
        assertEquals("=m18", GooglePhotosWebClient.buildFastStreamUrls(item, GPhotosVideoQuality.SD_360).first().takeLast(4))
        assertEquals("=m37", GooglePhotosWebClient.buildFastStreamUrls(item, GPhotosVideoQuality.ORIGINAL).first().takeLast(4))
    }

    @Test
    fun everyVideoQualityOnlyUsesPlayableMp4Streams() {
        val item = sampleVideo()
        val playable = setOf("=m18", "=m22", "=m37")
        GPhotosVideoQuality.entries.forEach { quality ->
            GooglePhotosWebClient.buildFastStreamUrls(item, quality).forEach { url ->
                assertTrue(
                    "$quality produced a non-playable stream: $url",
                    playable.any { url.endsWith(it) }
                )
            }
        }
    }

    @Test
    fun everyVideoQualityHasAnOrderedFallbackChain() {
        val item = sampleVideo()
        GPhotosVideoQuality.entries.forEach { quality ->
            val urls = GooglePhotosWebClient.buildFastStreamUrls(item, quality)
            assertTrue("$quality should produce candidates", urls.isNotEmpty())
            // The preferred format always comes first, then progressively safer fallbacks.
            assertEquals(item.thumbUrl + quality.formatSuffix, urls.first())
            assertEquals("$quality should end on a fallback", true, urls.size > 1)
        }
    }

    @Test
    fun videoQualityParsesLabelsCaseInsensitivelyWithAutoFallback() {
        assertEquals(GPhotosVideoQuality.HD_1080, GPhotosVideoQuality.fromLabel("1080p"))
        assertEquals(GPhotosVideoQuality.ORIGINAL, GPhotosVideoQuality.fromLabel("original"))
        assertEquals(GPhotosVideoQuality.P144, GPhotosVideoQuality.fromLabel("144p"))
        assertEquals(GPhotosVideoQuality.P240, GPhotosVideoQuality.fromLabel("240P"))
        assertEquals(GPhotosVideoQuality.SD_480, GPhotosVideoQuality.fromLabel("480p"))
        assertEquals(GPhotosVideoQuality.AUTO, GPhotosVideoQuality.fromLabel(null))
        assertEquals(GPhotosVideoQuality.AUTO, GPhotosVideoQuality.fromLabel("unknown"))
    }

    @Test
    fun webItemThumbHelpersHandleEmptyAndNonEmptyUrls() {
        val video = sampleVideo()
        assertTrue(video.isVideo)
        assertEquals("https://lh3.googleusercontent.com/pw/AP1Test=w480-h480-c-no", video.gridThumbUrl(480))
        val empty = sampleVideo(thumb = "")
        assertFalse(GooglePhotosWebClient.buildFastStreamUrls(empty, GPhotosVideoQuality.AUTO).isNotEmpty())
    }

    @Test
    fun parseStorageQuotaReadsValidAndRejectsInvalidPayloads() {
        val payload = JSONArray().apply {
            repeat(6) { put(JSONObject.NULL) }
            put(
                JSONArray().apply {
                    put(91_200_000L)
                    put(15_000_000_000L)
                    put(0L)
                    put(80_600_000L)
                }
            )
        }
        val parsed = GooglePhotosWebClient.parseStorageQuota(payload)
        assertNotNull(parsed)
        assertEquals(91_200_000L, parsed!!.totalUsedBytes)
        assertEquals(15_000_000_000L, parsed.totalAvailableBytes)
        assertEquals(80_600_000L, parsed.usedByPhotosBytes)

        assertNull(GooglePhotosWebClient.parseStorageQuota(null))
        assertNull(GooglePhotosWebClient.parseStorageQuota(JSONArray()))
        val badAvail = JSONArray().apply {
            repeat(6) { put(JSONObject.NULL) }
            put(JSONArray().apply { put(100L); put(0L); put(0L); put(50L) })
        }
        assertNull(GooglePhotosWebClient.parseStorageQuota(badAvail))
    }

    @Test
    fun countMediaPageItemsSplitsPhotosVideosDeduplicatesAndSumsInlineBytes() {
        val photoRow = JSONArray().apply {
            put("AF1QipPhoto1")
            put(JSONArray().apply { put("https://lh3.example/p1"); put(4000); put(3000) })
            put(1_700_000_000_000L)
            put(
                JSONObject().apply {
                    put("318563170", JSONArray().apply {
                        put(JSONArray().apply { put(0); put(2_500_000L); put(2) })
                    })
                }
            )
        }
        val videoRow = JSONArray().apply {
            put("AF1QipVideo1")
            put(JSONArray().apply { put("https://lh3.example/v1"); put(1920); put(1080) })
            put(1_700_000_001_000L)
            put(
                JSONObject().apply {
                    put("76647426", JSONArray().apply { put(14_200L) })
                    put("318563170", JSONArray().apply {
                        put(JSONArray().apply { put(0); put(18_000_000L); put(2) })
                    })
                }
            )
        }
        val duplicatePhoto = JSONArray().apply {
            put("AF1QipPhoto1")
            put(JSONArray())
        }
        val malformed = JSONArray().apply { put("") }
        val page = JSONArray().apply {
            put(photoRow)
            put(videoRow)
            put(duplicatePhoto)
            put(malformed)
            put(JSONObject.NULL)
        }

        val seen = HashSet<String>()
        val delta = GooglePhotosWebClient.countMediaPageItems(page, seen)
        assertEquals(1, delta.photos)
        assertEquals(1, delta.videos)
        assertEquals(2_500_000L, delta.photosBytes)
        assertEquals(18_000_000L, delta.videosBytes)

        // Second page containing same video key must not double-count.
        val page2 = JSONArray().apply {
            put(videoRow)
            put(JSONArray().apply { put("AF1QipPhoto2"); put(JSONArray()) })
        }
        val delta2 = GooglePhotosWebClient.countMediaPageItems(page2, seen)
        assertEquals(1, delta2.photos)
        assertEquals(0, delta2.videos)
        assertEquals(0L, delta2.photosBytes)
        assertEquals(0L, delta2.videosBytes)
    }

    @Test
    fun libraryCountsHelpersComputeTotalsAccurately() {
        val counts = GPhotosLibraryCounts(
            photosCount = 1200,
            videosCount = 85,
            archivedPhotosCount = 10,
            archivedVideosCount = 2,
            inlinePhotosBytes = 0L,
            inlineVideosBytes = 0L,
            isExact = true,
            updatedAtMs = 1_700_000_000_000L
        )
        assertEquals(1285, counts.totalCount)
        assertEquals(12, counts.archivedCount)
        assertEquals(1297, counts.totalWithArchiveCount)
        assertFalse(counts.hasInlineSizes)
        assertFalse(counts.hasResumableCheckpoint)
        assertTrue(counts.copy(inlineVideosBytes = 42L).hasInlineSizes)
        assertTrue(counts.copy(isExact = false, resumeCursor = "cur_page_4").hasResumableCheckpoint)
    }

    @Test
    fun parseDashboardPhotoSummaryExtractsEstimatesAndIgnoresUnrelatedPages() {
        val approxHtml = """
            <div>Google Photos</div><div><span>40,000+</span> photos</div>
        """.trimIndent()
        val approx = GooglePhotosWebClient.parseDashboardPhotoSummary(approxHtml)
        assertNotNull(approx)
        assertEquals(40_000, approx!!.photosCount)
        assertTrue(approx.photosPlus)
        assertNull(approx.videosCount)

        val splitHtml = """
            <a href="https://photos.google.com">Photos</a>
            <div>12&nbsp;345 photos</div><div>89 videos</div>
        """.trimIndent()
        val split = GooglePhotosWebClient.parseDashboardPhotoSummary(splitHtml)
        assertNotNull(split)
        assertEquals(12_345, split!!.photosCount)
        assertFalse(split.photosPlus)
        assertEquals(89, split.videosCount)
        assertFalse(split.videosPlus)

        assertNull(GooglePhotosWebClient.parseDashboardPhotoSummary("<html><body>Sign in to Google</body></html>"))
        assertNull(GooglePhotosWebClient.parseDashboardPhotoSummary(""))
    }
}
