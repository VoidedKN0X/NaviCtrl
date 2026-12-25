package com.vknxworks.navictrl.music

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** "Forgot PIN?" deletes the saved queue, whoever's it is, and says when it can't. */
class ForgetQueueTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun everythingOfTheQueueGoes() {
        for (name in listOf("queue.json", "queue.json.tmp", "other.json")) File(folder.root, name).writeText("x")
        assertTrue(MusicController.forgetQueue(folder.root))
        assertTrue(folder.root.list()!!.toList() == listOf("other.json"))
        assertTrue(MusicController.forgetQueue(folder.root))
    }

    @Test fun oneThatStaysIsSaid() {
        val queue = File(folder.root, "queue.json").apply { writeText("x") }
        folder.root.setWritable(false)
        try {
            assertFalse("this test needs a folder that can't be written to", queue.delete())
            assertFalse(MusicController.forgetQueue(folder.root))
        } finally {
            folder.root.setWritable(true)
        }
        assertTrue(MusicController.forgetQueue(folder.root))
    }
}
