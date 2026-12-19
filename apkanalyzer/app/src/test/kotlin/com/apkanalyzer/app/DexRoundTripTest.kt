package com.apkanalyzer.app

import com.apkanalyzer.app.core.DexTool
import com.apkanalyzer.app.core.Repacker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

/**
 * Exercises the real smali <-> dex pipeline (no mocks): write a real .smali source, assemble it
 * into a real classes.dex with the bundled smali assembler, then disassemble that dex back with
 * baksmali and check the class survives the round trip.
 */
class DexRoundTripTest {
    @Test fun smaliRoundTripsThroughRealDex() {
        val tmp = createTempDir("dexrt")
        val smaliSrc = File(tmp, "smali_in/com/test")
        smaliSrc.mkdirs()
        File(smaliSrc, "Hello.smali").writeText(
            """
            .class public Lcom/test/Hello;
            .super Ljava/lang/Object;

            .method public constructor <init>()V
                .registers 1
                invoke-direct {p0}, Ljava/lang/Object;-><init>()V
                return-void
            .end method

            .method public static greet()Ljava/lang/String;
                .registers 1
                const-string v0, "hi"
                return-object v0
            .end method
            """.trimIndent(),
        )

        val dex = File(tmp, "classes.dex")
        DexTool.assemble(File(tmp, "smali_in"), dex)
        assertTrue("classes.dex should have been written", dex.exists() && dex.length() > 0)

        val outSmali = File(tmp, "smali_out")
        val count = DexTool.disassemble(dex, outSmali)
        assertEquals(1, count)
        val roundTripped = File(outSmali, "com/test/Hello.smali")
        assertTrue("Hello.smali should exist after disassembly", roundTripped.exists())
        assertTrue(roundTripped.readText().contains("greet"))
    }

    @Test fun repackProducesAValidZip() {
        val tmp = createTempDir("repack")
        val src = File(tmp, "extracted")
        src.mkdirs()
        File(src, "assets").mkdirs()
        File(src, "assets/hello.txt").writeText("hello world")
        File(src, "META-INF").mkdirs()
        File(src, "META-INF/MANIFEST.MF").writeText("should be dropped")

        val out = File(tmp, "out.apk")
        Repacker.repack(src, out)
        assertTrue(out.exists())

        ZipFile(out).use { zip ->
            val names = zip.entries().toList().map { it.name }
            assertTrue(names.contains("assets/hello.txt"))
            assertTrue("old signature files must be stripped on repack", !names.contains("META-INF/MANIFEST.MF"))
            val text = zip.getInputStream(zip.getEntry("assets/hello.txt")).bufferedReader().readText()
            assertEquals("hello world", text)
        }
    }

    private fun createTempDir(prefix: String): File =
        File.createTempFile(prefix, "").let { it.delete(); it.mkdirs(); it }

    private fun java.util.Enumeration<out java.util.zip.ZipEntry>.toList(): List<java.util.zip.ZipEntry> {
        val l = ArrayList<java.util.zip.ZipEntry>()
        while (hasMoreElements()) l.add(nextElement())
        return l
    }
}
