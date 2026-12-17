package com.devicecare.app

import android.content.Context
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import com.devicecare.app.engine.JunkType
import com.devicecare.app.storage.Cleaner
import com.devicecare.app.storage.FileScanner
import com.devicecare.app.storage.FoundFile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Real files on disk: proves scanning finds the right things and deleting touches only what was chosen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CleanerTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun file(root: File, rel: String, bytes: Int = 100): File {
        val f = File(root, rel)
        f.parentFile!!.mkdirs()
        f.writeBytes(ByteArray(bytes) { 7 })
        return f
    }

    @Test
    fun scanFindsLeftoversAndIgnoresPhotosAndAndroidFolder() = runBlocking {
        val root = Environment.getExternalStorageDirectory()
        file(root, "Download/a.tmp")
        file(root, "Download/invoice.pdf.apk")
        file(root, "DCIM/Camera/keep.jpg", 5000)
        file(root, "Android/data/com.x/cache/b.tmp")
        file(root, "Pictures/.trashed-1700000000-IMG_1.jpg")
        File(root, "EmptyFolder").mkdirs()
        val all = JunkType.entries.toSet()
        val r = FileScanner.scan(all, root)
        val byName = r.items.associateBy { it.name }
        assertEquals(JunkType.TEMP, byName["a.tmp"]?.type)
        assertEquals(JunkType.RISKY, byName["invoice.pdf.apk"]?.type)
        assertEquals(JunkType.TRASH, byName[".trashed-1700000000-IMG_1.jpg"]?.type)
        assertEquals(JunkType.EMPTY_DIR, byName["EmptyFolder"]?.type)
        assertFalse("photos are never listed", byName.containsKey("keep.jpg"))
        assertFalse("Android/ is never scanned", byName.containsKey("b.tmp"))
    }

    @Test
    fun duplicatesKeepTheOldestCopy() = runBlocking {
        val root = Environment.getExternalStorageDirectory()
        val a = file(root, "Movies/clip.mp4", 2 * 1024 * 1024)
        val b = file(root, "Download/clip (1).mp4", 2 * 1024 * 1024)
        a.setLastModified(1_000_000_000L)
        b.setLastModified(2_000_000_000L)
        val r = FileScanner.scan(setOf(JunkType.DUPLICATE), root)
        val dups = r.items.filter { it.type == JunkType.DUPLICATE }
        assertEquals(1, dups.size)
        assertEquals("clip (1).mp4", dups[0].name)
    }

    @Test
    fun deleteRemovesOnlyChosenFilesAndRefusesUnsafePaths() = runBlocking {
        val root = Environment.getExternalStorageDirectory()
        val chosen = file(root, "Download/old.tmp", 3000)
        val notChosen = file(root, "Download/other.tmp")
        val photo = file(root, "DCIM/Camera/keep.jpg", 5000)
        val androidFile = file(root, "Android/data/com.x/cache/b.tmp")
        val outside = File(ctx.filesDir, "outside.tmp").also { it.writeText("x") }
        val emptyDir = File(root, "EmptyFolder").also { it.mkdirs() }
        val notEmpty = File(root, "NotEmpty").also { it.mkdirs(); File(it, "f.txt").writeText("x") }

        fun ff(f: File, t: JunkType) = FoundFile(f.absolutePath, f.absolutePath.removePrefix(root.absolutePath).trim('/'), f.length(), t)
        val res = Cleaner.delete(
            ctx,
            listOf(
                ff(chosen, JunkType.TEMP),
                ff(photo, JunkType.TEMP),            // inside shared storage and explicitly chosen by the caller
                ff(androidFile, JunkType.TEMP),      // protected folder
                ff(outside, JunkType.TEMP),          // outside shared storage
                ff(emptyDir, JunkType.EMPTY_DIR),
                ff(notEmpty, JunkType.EMPTY_DIR),    // not actually empty
            ),
            secure = true,
        )
        assertFalse("chosen file deleted", chosen.exists())
        assertTrue("unchosen file untouched", notChosen.exists())
        assertTrue("Android/ file refused", androidFile.exists())
        assertTrue("outside file refused", outside.exists())
        assertFalse("empty dir removed", emptyDir.exists())
        assertTrue("non-empty dir kept", notEmpty.exists() && File(notEmpty, "f.txt").exists())
        // the photo was explicitly passed in by the caller, so it is deleted; the UI never lists photos by itself
        assertFalse(photo.exists())
        assertEquals(3, res.deleted)
        assertEquals(3, res.failed.size)
        assertEquals(3000L + 5000L, res.freed)
    }
}
