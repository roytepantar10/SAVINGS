package com.savings.app.data

import java.io.File
import java.io.FileOutputStream
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption

class RestoreRolledBackException(cause: Throwable) : Exception(cause)
class RestoreIncompleteException(cause: Throwable) : Exception(cause)

/**
 * Makes a change spanning several stores all-or-nothing. The previous state is written to [file]
 * before anything is modified, and deleting [file] is the commit. While it exists, [recover]
 * puts the previous state back. [apply] must replace everything and be safe to repeat.
 */
class RestoreJournal<S>(
    private val file: File,
    private val encode: (S) -> String,
    private val decode: (String) -> S,
    private val snapshot: suspend () -> S,
    private val apply: suspend (S) -> Unit,
) {
    suspend fun run(target: S) {
        recover() // never overwrite an older, unrecovered snapshot
        write(encode(snapshot()))
        try {
            apply(target)
            clear()
        } catch (failure: Throwable) {
            try {
                recover()
            } catch (again: Throwable) {
                failure.addSuppressed(again)
                throw RestoreIncompleteException(failure)
            }
            throw RestoreRolledBackException(failure)
        }
    }

    /** Returns true if an unfinished change was rolled back. Keeps [file] if that fails. */
    suspend fun recover(): Boolean {
        if (!file.exists()) return false
        apply(decode(file.readText()))
        clear()
        return true
    }

    /** Written aside and renamed, so [file] is either complete or absent. */
    private fun write(text: String) {
        val temp = File(file.path + ".tmp")
        FileOutputStream(temp).use { it.write(text.toByteArray()); it.fd.sync() }
        check(temp.renameTo(file)) { "Couldn't create the recovery file." }
        // Best effort: make the rename itself durable.
        runCatching { FileChannel.open(file.absoluteFile.parentFile!!.toPath(), StandardOpenOption.READ).use { it.force(true) } }
    }

    private fun clear() = check(!file.exists() || file.delete()) { "Couldn't remove the recovery file." }
}
