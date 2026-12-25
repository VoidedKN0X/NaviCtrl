package com.vknxworks.navictrl.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/** A server that takes a change and ends the connection without an answer must have got it once. */
class SentOnceTest {
    /** How many times the server took a change ([kept]: over a connection that was used before). */
    private fun taken(kept: Boolean, change: suspend (Int, OkHttpClient) -> Unit): Int {
        val taken = AtomicInteger()
        val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        thread(isDaemon = true) {
            while (true) {
                val c = runCatching { server.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    runCatching {
                        val r = c.getInputStream().bufferedReader()
                        while (true) {
                            val head = generateSequence { r.readLine()?.ifEmpty { null } }.toList().ifEmpty { break }
                            if ("/rest/ping?" !in head[0]) {
                                repeat(head.firstOrNull { it.startsWith("Content-Length: ") }?.substringAfter(": ")?.toInt() ?: 0) { r.read() }
                                taken.incrementAndGet()
                                break
                            }
                            c.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: ${PONG.length}\r\n\r\n$PONG".toByteArray())
                        }
                    }
                    runCatching { c.close() }
                }
            }
        }
        val http = OkHttpClient()
        try {
            runBlocking {
                if (kept) runCatching { (1..3).map { async(Dispatchers.IO) { client(server.localPort, http).ping() } }.awaitAll() }
                val error = runCatching { change(server.localPort, http) }.exceptionOrNull()
                assertTrue(error != null) // Its text needs the app, which a unit test has not.
            }
        } finally {
            server.close()
        }
        return taken.get()
    }

    private fun client(port: Int, http: OkHttpClient) = SubsonicClient("http://127.0.0.1:$port", "alice", "secret", http)

    @Test fun aChangeGoesOutOnce() {
        for (kept in listOf(false, true)) {
            assertEquals(1, taken(kept) { port, http -> client(port, http).updatePlaylist("1", add = listOf("2")) })
            assertEquals(1, taken(kept) { port, http -> client(port, http).createPlaylist("a") })
            assertEquals(1, taken(kept) { port, http -> client(port, http).scrobble("1", true) })
        }
    }

    /** Between two songs the server closes the kept connection: a change must not fail for that. */
    @Test fun aClosedConnectionDoesNotFailAChange() {
        val taken = AtomicInteger()
        val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        thread(isDaemon = true) {
            while (true) {
                val c = runCatching { server.accept() }.getOrNull() ?: break
                runCatching {
                    val head = generateSequence { c.getInputStream().bufferedReader().readLine()?.ifEmpty { null } }.first()
                    if ("/rest/scrobble?" in head) taken.incrementAndGet()
                    c.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: ${PONG.length}\r\n\r\n$PONG".toByteArray())
                }
                runCatching { c.close() }
            }
        }
        try {
            runBlocking { client(server.localPort, OkHttpClient()).run { ping(); scrobble("1", true); ping(); scrobble("1", true) } }
        } finally {
            server.close()
        }
        assertEquals(2, taken.get())
    }

    private companion object {
        const val PONG = """{"subsonic-response":{"status":"ok","version":"1.16.1"}}"""
    }
}
