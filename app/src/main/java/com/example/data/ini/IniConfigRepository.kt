package com.example.data.ini

import android.content.Context
import android.net.Uri
import com.example.data.model.IniConfigDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class IniConfigRepository(private val context: Context) {

    companion object {
        const val CONFIG_FILE_NAME = "led_nodes.ini"
    }

    private fun resolveConfigFile(): File {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }
        return File(baseDir, CONFIG_FILE_NAME)
    }

    fun getConfigFilePath(): String = resolveConfigFile().absolutePath

    suspend fun loadOrCreateDefault(): Pair<IniConfigDocument, String> = withContext(Dispatchers.IO) {
        val file = resolveConfigFile()
        if (!file.exists()) {
            val defaultText = IniConfigParser.serialize(IniConfigParser.defaultDocument)
            file.writeText(defaultText, Charsets.UTF_8)
            return@withContext IniConfigParser.defaultDocument to defaultText
        }

        val rawText = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        when (val parsed = IniConfigParser.parse(rawText)) {
            is IniParseResult.Success -> parsed.document to rawText
            is IniParseResult.Failure -> {
                val defaultText = IniConfigParser.serialize(IniConfigParser.defaultDocument)
                file.writeText(defaultText, Charsets.UTF_8)
                IniConfigParser.defaultDocument to defaultText
            }
        }
    }

    suspend fun saveDocument(document: IniConfigDocument): String = withContext(Dispatchers.IO) {
        val serialized = IniConfigParser.serialize(document)
        resolveConfigFile().writeText(serialized, Charsets.UTF_8)
        serialized
    }

    suspend fun saveRawIniText(rawText: String): IniParseResult = withContext(Dispatchers.IO) {
        val parsed = IniConfigParser.parse(rawText)
        if (parsed is IniParseResult.Success) {
            val normalizedText = IniConfigParser.serialize(parsed.document)
            resolveConfigFile().writeText(normalizedText, Charsets.UTF_8)
        }
        parsed
    }

    suspend fun resetToDefault(): Pair<IniConfigDocument, String> = withContext(Dispatchers.IO) {
        val defaultText = IniConfigParser.serialize(IniConfigParser.defaultDocument)
        resolveConfigFile().writeText(defaultText, Charsets.UTF_8)
        IniConfigParser.defaultDocument to defaultText
    }

    suspend fun importFromUri(uri: Uri): IniParseResult = withContext(Dispatchers.IO) {
        val content = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }
        }.getOrNull() ?: return@withContext IniParseResult.Failure("无法读取所选 INI 文件")

        val parsed = IniConfigParser.parse(content)
        if (parsed is IniParseResult.Success) {
            val serialized = IniConfigParser.serialize(parsed.document)
            resolveConfigFile().writeText(serialized, Charsets.UTF_8)
        }
        parsed
    }

    suspend fun exportToUri(uri: Uri, rawText: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val output = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("无法打开目标文件写入流")
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(rawText)
            }
        }
    }
}
