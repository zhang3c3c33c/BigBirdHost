package com.example.hrhostclone.data.model

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.hrhostclone.core.legacy.ModelEntry
import com.example.hrhostclone.core.legacy.ModelKind
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

interface ModelRepository {
    fun scan(): List<ModelEntry>
    fun import(uri: Uri): String?
}

@Singleton
class PrivateStorageModelRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ModelRepository {
    override fun import(uri: Uri): String? {
        val fileName = resolveDisplayName(context.contentResolver, uri)
            .ifBlank { "model_${System.currentTimeMillis()}" }
        val target = File(modelDirectory(), fileName)
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            fileName
        }.getOrNull()
    }

    override fun scan(): List<ModelEntry> {
        val files = modelDirectory().listFiles()?.filter(File::isFile).orEmpty()
        data class PairHolder(var param: File? = null, var bin: File? = null)
        val pairs = mutableMapOf<String, PairHolder>()
        files.forEach { file ->
            when (file.extension.lowercase()) {
                "param" -> pairs.getOrPut(file.nameWithoutExtension) { PairHolder() }.param = file
                "bin" -> pairs.getOrPut(file.nameWithoutExtension) { PairHolder() }.bin = file
            }
        }

        val pairedBases = mutableSetOf<String>()
        val result = mutableListOf<ModelEntry>()
        pairs.toSortedMap().forEach { (base, holder) ->
            if (holder.param != null && holder.bin != null) {
                result += ModelEntry(
                    name = "$base (NCNN)",
                    kind = ModelKind.NCNN,
                    paramPath = holder.param!!.absolutePath,
                    binPath = holder.bin!!.absolutePath,
                )
                pairedBases += base
            }
        }
        files.sortedBy { it.name.lowercase() }.forEach { file ->
            if (file.nameWithoutExtension in pairedBases && file.extension.lowercase() in setOf("param", "bin")) return@forEach
            result += ModelEntry(
                name = file.name,
                kind = if (file.extension.equals("onnx", ignoreCase = true)) ModelKind.ONNX else ModelKind.FILE,
                filePath = file.absolutePath,
            )
        }
        return result
    }

    private fun modelDirectory(): File = File(context.filesDir, "models").apply { mkdirs() }

    private fun resolveDisplayName(resolver: ContentResolver, uri: Uri): String {
        val queried = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else ""
            }.orEmpty()
        }.getOrDefault("")
        return queried.ifBlank { uri.lastPathSegment?.substringAfterLast('/').orEmpty() }
    }
}
