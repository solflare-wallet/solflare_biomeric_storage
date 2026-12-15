package design.codeux.biometric_storage

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class AtomicFileWriteTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a write replaces the old content and leaves no temporary file`() {
        val file = File(folder.root, "secure_item.v2.txt")
        file.writeBytes(byteArrayOf(1, 2, 3, 4))

        writeAtomically(file, byteArrayOf(9, 8))

        assertArrayEquals(byteArrayOf(9, 8), file.readBytes())
        assertFalse(pendingFileOf(file).exists())
    }

    @Test
    fun `a write creates a file that does not exist yet`() {
        val file = File(folder.root, "secure_item.v2.txt")

        writeAtomically(file, byteArrayOf(7))

        assertArrayEquals(byteArrayOf(7), file.readBytes())
    }

    @Test
    fun `a temporary file left by a write that was cut short does not reach the next write`() {
        val file = File(folder.root, "secure_item.v2.txt")
        file.writeBytes(byteArrayOf(1, 2, 3, 4))
        pendingFileOf(file).writeBytes(byteArrayOf(5, 5, 5, 5, 5, 5, 5, 5))

        writeAtomically(file, byteArrayOf(9, 8))

        assertArrayEquals(byteArrayOf(9, 8), file.readBytes())
        assertFalse(pendingFileOf(file).exists())
    }

    @Test
    fun `a write that cannot finish keeps the old content whole and removes its temporary file`() {
        val file = File(folder.root, "secure_item.v2.txt")
        file.writeBytes(byteArrayOf(1, 2, 3, 4))
        // A folder in place of the temporary file makes the write fail before the rename.
        assertTrue(pendingFileOf(file).mkdir())

        try {
            writeAtomically(file, byteArrayOf(9, 8))
            fail("The write did not report its failure")
        } catch (expected: IOException) {
            // The failure reaches the caller, as the plain write's failure did.
        }

        assertArrayEquals(byteArrayOf(1, 2, 3, 4), file.readBytes())
        assertFalse(pendingFileOf(file).exists())
    }
}
