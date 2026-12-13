package com.reiux.lumen.data.network

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GooglePhotosWebClientParserTest {

    @Test
    fun peopleSearchTokenRoundTripsNameAndClusterKey() {
        val clusterKey = "AF1QipNuXyz1234567890abcdefghijk123456"
        val encoded = GooglePhotosWebClient.buildPeopleSearchToken("Me", clusterKey)
        val decoded = GooglePhotosWebClient.decodePeopleSearchToken(encoded)
        assertNotNull(decoded)
        assertEquals("Me", decoded?.first)
        assertEquals(clusterKey, decoded?.second)
    }

    @Test
    fun peopleSearchTokenHandlesUnnamedCluster() {
        val clusterKey = "AF1QipAbcDefGhIjKlMnOpQrStUvWxYz1234567"
        val encoded = GooglePhotosWebClient.buildPeopleSearchToken("", clusterKey)
        val decoded = GooglePhotosWebClient.decodePeopleSearchToken(encoded)
        assertNotNull(decoded)
        assertNull(decoded?.first)
        assertEquals(clusterKey, decoded?.second)
    }

    @Test
    fun extractMemoriesParsesLiveFeaturedMemoryFromAfInitDataCallback() {
        val memKey = "AF1QipMemoryFeatured1234567890abcdefghijk"
        val coverMediaKey = "AF1QipItemCover1234567890abcdefghijklmno"
        val html = """
            <html><script>
            AF_initDataCallback({key: 'ds:1', hash: '9', data:[
              [
                ["$memKey"],
                null,
                null,
                ["$coverMediaKey", ["https://photos.fife.usercontent.google.com/pw/AP1GczTestCover=w640", 1200, 900], 1700000000000, "dedup1", null, 1700000000000],
                null, null, null, null, null, null, null,
                [null, [[null, null, null, [[null, null, "Featured scenes 2024"]]]]]
              ]
            ], sideChannel: {}});
            </script></html>
        """.trimIndent()

        val callbacks = GooglePhotosWebClient.extractAfInitDataCallbacks(html)
        assertEquals(1, callbacks.size)

        val out = linkedMapOf<String, GooglePhotosMemory>()
        callbacks.forEach { GooglePhotosWebClient.extractMemoriesFromJson(it, out) }

        val parsed = out[memKey]
        assertNotNull(parsed)
        assertEquals("Featured scenes 2024", parsed?.title)
        assertEquals("./memory/featured/$memKey", parsed?.href)
        assertTrue(parsed?.coverUrl?.startsWith("https://photos.fife.usercontent.google.com/pw/AP1GczTestCover") == true)
    }

    @Test
    fun extractPeopleParsesMeAndHiddenStatusFlags() {
        val meKey = "AF1QipPersonMeCluster1234567890abcdefghij"
        val hiddenKey = "AF1QipHiddenCluster1234567890abcdefghijkl"
        val json = """
            [
              [
                ["$meKey", ["1055", "9988"]],
                ["https://photos.fife.usercontent.google.com/pw/AP1FaceMe", 0, 0, 95, 0, "Pankaj"],
                null, null, null, null, null, [1, 2], null, null, null, null, null, null, 1
              ],
              [
                ["$hiddenKey", ["1055", "7766"]],
                ["https://lh3.googleusercontent.com/pw/AP1FaceHidden", 0, 0, 12, 0, ""],
                null, null, null, null, null, [2, 1], null, null, null, null, null, null, 2
              ]
            ]
        """.trimIndent()

        val out = linkedMapOf<String, GooglePhotosPersonCluster>()
        GooglePhotosWebClient.extractPeopleFromJson(JSONArray(json), out)

        val me = out[meKey]
        assertNotNull(me)
        assertEquals("Pankaj", me?.name)
        assertTrue(me?.isMe == true)
        assertFalse(me?.isHidden == true)

        val hidden = out[hiddenKey]
        assertNotNull(hidden)
        assertTrue(hidden?.isHidden == true)
        assertFalse(hidden?.isMe == true)
    }
}
