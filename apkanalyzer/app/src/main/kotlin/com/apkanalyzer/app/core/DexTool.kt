package com.apkanalyzer.app.core

import com.android.tools.smali.baksmali.Baksmali
import com.android.tools.smali.baksmali.BaksmaliOptions
import com.android.tools.smali.dexlib2.DexFileFactory
import com.android.tools.smali.dexlib2.Opcodes
import java.io.File

/**
 * Real dex <-> smali conversion using the dexlib2/baksmali/smali libraries — the same engine
 * professional reverse-engineering tools (and Android's own build tools) are built on. No source
 * reconstruction (that would need a full Java decompiler); smali is the real, standard,
 * editable disassembly of Android bytecode.
 */
object DexTool {
    /** API level used to interpret bytecode. 33 covers virtually every opcode in shipped apps. */
    private const val API_LEVEL = 33

    fun findDexFiles(extractedDir: File): List<File> =
        extractedDir.listFiles { f -> f.isFile && Regex("classes\\d*\\.dex").matches(f.name) }
            ?.sortedBy { it.name } ?: emptyList()

    /** Disassembles every class of [dexFile] into real, editable .smali text files under [outDir]. */
    fun disassemble(dexFile: File, outDir: File): Int {
        outDir.mkdirs()
        val opcodes = Opcodes.forApi(API_LEVEL)
        val dex = DexFileFactory.loadDexFile(dexFile, opcodes)
        val options = BaksmaliOptions().apply {
            apiLevel = API_LEVEL
            parameterRegisters = true
            localsDirective = true
            sequentialLabels = true
            debugInfo = true
            codeOffsets = false
            accessorComments = true
            normalizeVirtualMethods = false
        }
        val jobs = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        Baksmali.disassembleDexFile(dex, outDir, jobs, options)
        return dex.classes.size
    }

    /** Reassembles every .smali file under [smaliRoot] into one real classes.dex. */
    fun assemble(smaliRoot: File, outDexFile: File) {
        val files = smaliRoot.walkTopDown().filter { it.isFile && it.extension == "smali" }.map { it.path }.toList()
        if (files.isEmpty()) throw IllegalStateException("لا توجد ملفات smali لإعادة بنائها")
        val options = com.android.tools.smali.smali.SmaliOptions().apply {
            apiLevel = API_LEVEL
            outputDexFile = outDexFile.path
            jobs = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        }
        val ok = com.android.tools.smali.smali.Smali.assemble(options, files)
        if (!ok) throw IllegalStateException("فشلت إعادة تجميع smali إلى dex (راجع الأخطاء داخل الكود)")
    }
}
