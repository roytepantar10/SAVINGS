package com.savings.app

import com.savings.app.data.*
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RestoreJournalTest {
    @get:Rule val folder = TemporaryFolder()
    private var database = "old"
    private var settings = "old"
    private var failOn = setOf<String>()

    private val file by lazy { File(folder.root, "journal") }
    private fun journal() = RestoreJournal<String>(file, { it }, { it }, { database }) { value ->
        database = value
        check(value !in failOn) { "settings write failed" }
        settings = value
    }

    @Test fun successCommits() = runBlocking {
        journal().run("new")
        assertEquals("new" to "new", database to settings)
        assertFalse(file.exists())
    }

    @Test fun failureRollsBack() = runBlocking {
        failOn = setOf("new")
        assertTrue(runCatching { journal().run("new") }.exceptionOrNull() is RestoreRolledBackException)
        assertEquals("old" to "old", database to settings)
        assertFalse(file.exists())
    }

    @Test fun failedRollbackIsRetriedLater() = runBlocking {
        failOn = setOf("new", "old")
        assertTrue(runCatching { journal().run("new") }.exceptionOrNull() is RestoreIncompleteException)
        assertTrue(file.exists())
        failOn = emptySet()
        assertTrue(journal().recover())
        assertEquals("old" to "old", database to settings)
        assertFalse(file.exists())
    }
}
