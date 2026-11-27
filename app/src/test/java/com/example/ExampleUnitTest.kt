package com.example

import com.example.data.network.NetworkClientFactory
import com.example.data.network.StremioAddonRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun kodiPipeUrlExtractsCleanUrlAndDecodedHeaders() {
        val repo = StremioAddonRepository()
        val raw = "https://cdn.example.com/live/master.m3u8|User-Agent=Vesper%2F1.0&Referer=https%3A%2F%2Fexample.com%2F"
        val (cleanUrl, headers) = repo.splitKodiPipeUrl(raw)

        assertEquals("https://cdn.example.com/live/master.m3u8", cleanUrl)
        assertEquals("Vesper/1.0", headers["User-Agent"])
        assertEquals("https://example.com/", headers["Referer"])
    }

    @Test
    fun hopByHopHeadersAreStrippedWhilePreservingAuthAndReferer() {
        val repo = StremioAddonRepository()
        val input = mapOf(
            "Host" to "bad-host.example",
            "Content-Length" to "999",
            "Transfer-Encoding" to "chunked",
            "Connection" to "keep-alive",
            "Referer" to "https://stream.example.com/",
            "Authorization" to "Bearer secret-token",
            "Origin" to "https://stream.example.com"
        )
        val sanitized = repo.stripHopByHopHeaders(input)

        assertFalse(sanitized.containsKey("Host"))
        assertFalse(sanitized.containsKey("Content-Length"))
        assertFalse(sanitized.containsKey("Transfer-Encoding"))
        assertFalse(sanitized.containsKey("Connection"))
        assertEquals("https://stream.example.com/", sanitized["Referer"])
        assertEquals("Bearer secret-token", sanitized["Authorization"])
        assertEquals("https://stream.example.com", sanitized["Origin"])
    }

    @Test
    fun manifestUrlNormalizationHandlesStremioAndBaseUrls() {
        val repo = StremioAddonRepository()
        assertEquals(
            "https://addon.example.com/manifest.json",
            repo.normalizeManifestUrl("stremio://addon.example.com/manifest.json")
        )
        assertEquals(
            "https://addon.example.com/manifest.json",
            repo.normalizeManifestUrl("https://addon.example.com/")
        )
        assertEquals(
            "https://addon.example.com",
            repo.manifestToBaseUrl("https://addon.example.com/manifest.json")
        )
    }

    @Test
    fun httpProxyParserValidatesHostAndPort() {
        assertNotNull(NetworkClientFactory.parseHttpProxy("127.0.0.1:8080"))
        assertNotNull(NetworkClientFactory.parseHttpProxy("http://proxy.local:3128"))
        assertNull(NetworkClientFactory.parseHttpProxy(""))
        assertNull(NetworkClientFactory.parseHttpProxy("invalid-no-port"))
    }
}
