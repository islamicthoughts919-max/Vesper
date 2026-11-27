package com.example.data.network

import okhttp3.ConnectionSpec
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * In-memory session CookieJar that retains Set-Cookie tokens across HTTP redirects,
 * HLS master/media playlists, DASH manifests, and media segments.
 */
class SessionCookieJar : CookieJar {
    private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val hostKey = url.host.lowercase()
        val existing = cookieStore.getOrPut(hostKey) { mutableListOf() }
        synchronized(existing) {
            cookies.forEach { incoming ->
                existing.removeAll { it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path }
                if (incoming.expiresAt > System.currentTimeMillis()) {
                    existing.add(incoming)
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val matched = mutableListOf<Cookie>()
        cookieStore.values.forEach { list ->
            synchronized(list) {
                val iter = list.iterator()
                while (iter.hasNext()) {
                    val cookie = iter.next()
                    if (cookie.expiresAt <= now) {
                        iter.remove()
                    } else if (cookie.matches(url)) {
                        matched.add(cookie)
                    }
                }
            }
        }
        return matched
    }

    fun clear() {
        cookieStore.clear()
    }
}

object NetworkClientFactory {
    const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val sharedCookieJar = SessionCookieJar()

    fun createClient(
        httpProxySpec: String = "",
        connectTimeoutSec: Long = 18L,
        readTimeoutSec: Long = 28L,
        writeTimeoutSec: Long = 20L,
        useSharedSessionCookies: Boolean = true
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .cookieJar(if (useSharedSessionCookies) sharedCookieJar else SessionCookieJar())
            .connectionSpecs(
                listOf(
                    ConnectionSpec.MODERN_TLS,
                    ConnectionSpec.COMPATIBLE_TLS,
                    ConnectionSpec.CLEARTEXT
                )
            )
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .writeTimeout(writeTimeoutSec, TimeUnit.SECONDS)

        parseHttpProxy(httpProxySpec)?.let { proxy ->
            builder.proxy(proxy)
        }

        return builder.build()
    }

    fun parseHttpProxy(spec: String): Proxy? {
        val trimmed = spec.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
        if (trimmed.isBlank()) return null
        val colonIdx = trimmed.lastIndexOf(':')
        if (colonIdx <= 0 || colonIdx >= trimmed.lastIndex) return null
        val host = trimmed.substring(0, colonIdx).trim()
        val port = trimmed.substring(colonIdx + 1).trim().toIntOrNull() ?: return null
        if (host.isBlank() || port !in 1..65535) return null
        return Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port))
    }

    fun clearSessionCookies() {
        sharedCookieJar.clear()
    }
}
