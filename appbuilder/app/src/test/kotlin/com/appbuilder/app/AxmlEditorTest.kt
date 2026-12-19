package com.appbuilder.app

import com.appbuilder.app.core.AxmlEditor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AxmlEditorTest {

    private fun loadRealShellManifest(): ByteArray {
        val resource = javaClass.classLoader!!.getResourceAsStream("shell_AndroidManifest.xml")
            ?: throw IllegalStateException("fixture missing")
        return resource.readBytes()
    }

    @Test
    fun patchesPackageAndLabelInARealCompiledManifest() {
        val original = loadRealShellManifest()

        val patched = AxmlEditor.replaceStrings(
            original,
            mapOf(
                "com.appbuilder.genplaceholder" to "com.example.myrealapp",
                "APPBUILDER_LABEL_PLACEHOLDER_TOKEN_0001" to "تطبيقي الجديد",
                "APPBUILDER_VERSION_PLACEHOLDER_TOKEN_0001" to "2.3.1"
            )
        )

        // Output must still be a structurally valid AXML the Android platform / aapt2 can parse.
        assertEquals(0x0003, patched[0].toInt() and 0xFF or ((patched[1].toInt() and 0xFF) shl 8))

        val text = String(patched, Charsets.UTF_16LE)
        assertTrue("new package string missing", text.contains("com.example.myrealapp"))
        assertTrue("new label missing", text.contains("تطبيقي الجديد"))
        assertTrue("new version missing", text.contains("2.3.1"))
        assertTrue("old placeholder package leaked", !text.contains("com.appbuilder.genplaceholder"))
        assertTrue("old placeholder label leaked", !text.contains("APPBUILDER_LABEL_PLACEHOLDER_TOKEN_0001"))

        val outFile = File.createTempFile("patched_manifest", ".xml")
        outFile.writeBytes(patched)
        // Validate with the real aapt2 binary shipped with the Android SDK, when available,
        // so the test proves the output is accepted by Android's own tooling, not just "parses".
        val aapt2 = File("/opt/gd/sdk/build-tools/34.0.0/aapt2")
        if (aapt2.exists()) {
            val dummyApk = File.createTempFile("dummy", ".zip")
            java.util.zip.ZipOutputStream(dummyApk.outputStream()).use { zip ->
                zip.putNextEntry(java.util.zip.ZipEntry("AndroidManifest.xml"))
                zip.write(patched)
                zip.closeEntry()
            }
            val proc = ProcessBuilder(aapt2.path, "dump", "badging", dummyApk.path)
                .redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText()
            val code = proc.waitFor()
            assertEquals("aapt2 rejected patched manifest: $out", 0, code)
            assertTrue(out.contains("com.example.myrealapp"))
        }
    }

    @Test
    fun leavesManifestUntouchedWhenNoMatchFound() {
        val original = loadRealShellManifest()
        val patched = AxmlEditor.replaceStrings(original, mapOf("no.such.string" to "x"))
        assertEquals(original.size, patched.size)
        assertTrue(original.contentEquals(patched))
    }
}
