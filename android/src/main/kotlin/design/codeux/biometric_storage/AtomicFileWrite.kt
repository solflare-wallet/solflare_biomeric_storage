package design.codeux.biometric_storage

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Writes [bytes] to [file] in one step. The bytes go to [pendingFileOf] in the same folder, reach the disk, and then
 * replace [file] by a rename. A process or a phone that stops at any moment leaves the old content or the new one,
 * never a part of one.
 *
 * A plain write empties the file before it writes. On f2fs a forced restart then left files that no longer decrypt,
 * up to about 18 seconds after the write.
 */
internal fun writeAtomically(file: File, bytes: ByteArray) {
    val pending = pendingFileOf(file)
    try {
        FileOutputStream(pending).use { output ->
            output.write(bytes)
            output.fd.sync()
        }
        if (!pending.renameTo(file)) {
            throw IOException("Could not replace $file")
        }
    } catch (ex: Exception) {
        pending.delete()
        throw ex
    }
}

/** The temporary file of [writeAtomically]. It exists only while a write runs, or after a write that was cut short. */
internal fun pendingFileOf(file: File) = File(file.parentFile, "${file.name}.pending")
