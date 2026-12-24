package com.vknxworks.navictrl.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

/** What was set aside joins what was saved since. */
class LocalStateTest {
    private fun playlist(id: String, name: String, created: Long) = LocalServer.LocalPlaylist(id, name, songs = listOf("1"), created = created)

    @Test fun nothingOfEitherGetsLost() {
        val older = LocalServer.State(mapOf("1" to 5L), mapOf("1" to 3), mapOf("1" to 4L), mapOf("1" to 9L), listOf(playlist("pl1", "Old", 1), playlist("pl2", "Both", 2)), 3)
        val now = LocalServer.State(mapOf("2" to 6L), mapOf("1" to 5), mapOf("1" to 1L), mapOf("1" to 20L), listOf(playlist("pl1", "New", 7), playlist("pl2", "Both", 2)), 3)
        val all = LocalServer.together(now, older)
        assertEquals(setOf("1", "2"), all.starred.keys)
        assertEquals(5, all.ratings["1"])
        assertEquals(5L, all.plays["1"])
        assertEquals(20L, all.lastPlayed["1"])
        assertEquals(listOf("pl3" to "Old", "pl1" to "New", "pl2" to "Both"), all.playlists.map { it.id to it.name })
        assertEquals(4, all.nextPlaylist)
    }

    @Test fun anEmptyStartTakesEverythingBack() {
        val older = LocalServer.State(playlists = listOf(playlist("pl1", "Old", 1)), nextPlaylist = 2)
        assertEquals(older, LocalServer.together(LocalServer.State(), older))
    }
}
