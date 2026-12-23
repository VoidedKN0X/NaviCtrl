package com.vknxworks.navictrl.music

import com.vknxworks.navictrl.data.api.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioTest {
    @Test fun playlistFiles() {
        assertTrue(Radio.isPlaylistFile("https://radio.example.org/live.m3u"))
        assertTrue(Radio.isPlaylistFile("http://radio.example.org/a/LISTEN.PLS?sid=1"))
        assertFalse(Radio.isPlaylistFile("https://radio.example.org/live.mp3"))
        assertFalse(Radio.isPlaylistFile("https://radio.example.org/live?file=x.m3u"))
    }

    @Test fun streamInPlaylist() {
        assertEquals(Radio.Found.Stream("http://radio.example.org:8000/live"), Radio.streamIn("[playlist]\nNumberOfEntries=2\nFile1=http://radio.example.org:8000/live\nFile2=http://b.example.org/\n"))
        assertEquals(Radio.Found.Stream("https://radio.example.org/live"), Radio.streamIn("\uFEFF#EXTM3U\r\n#EXTINF:-1,Example\r\nhttps://radio.example.org/live\r\n"))
        assertEquals(Radio.Found.Hls, Radio.streamIn("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1\nhttps://radio.example.org/a.m3u8"))
        assertEquals(Radio.Found.Nothing, Radio.streamIn("<html>no</html>"))
    }

    private val a = Song("a")
    private val b = Song("b")
    private val r = Song("radio:1")

    @Test fun stationsAreNotSaved() {
        assertEquals(QueueToSave(listOf(a, b), 1, 5000), songsOnly(listOf(a, b), 1, 5000))
        assertEquals(QueueToSave(emptyList(), 0, 0), songsOnly(listOf(r), 0, 5000))
        assertEquals(QueueToSave(listOf(a, b), 0, 0), songsOnly(listOf(r, a, b), 0, 5000))
        assertEquals(QueueToSave(listOf(a, b), 1, 5000), songsOnly(listOf(r, a, b), 2, 5000))
    }
}
