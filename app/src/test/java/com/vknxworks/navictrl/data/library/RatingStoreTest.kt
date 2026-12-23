package com.vknxworks.navictrl.data.library

import org.junit.Assert.assertEquals
import org.junit.Test

class RatingStoreTest {
    @Test
    fun aTapRatesAndTheSameStarAgainClears() {
        assertEquals(3, RatingStore.afterTap(0, 3))
        assertEquals(5, RatingStore.afterTap(3, 5))
        assertEquals(0, RatingStore.afterTap(4, 4))
        assertEquals(5, RatingStore.afterTap(2, 9))
    }

    @Test
    fun thisSessionsChangeWinsOverTheServersValue() {
        assertEquals(0, RatingStore.of(emptyMap(), "a", null))
        assertEquals(4, RatingStore.of(emptyMap(), "a", 4))
        assertEquals(2, RatingStore.of(mapOf("a" to 2), "a", 4))
        assertEquals(0, RatingStore.of(mapOf("a" to 0), "a", 4))
        assertEquals(5, RatingStore.of(emptyMap(), "a", 9))
    }
}
