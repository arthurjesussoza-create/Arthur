package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.FileEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class FilesRepository(private val context: Context) {

    private val workspaceRoot: File
        get() {
            val dir = File(context.filesDir, "rat_workspace")
            if (!dir.exists()) {
                dir.mkdirs()
                seedInitialWorkspace(dir)
            }
            return dir
        }

    private fun seedInitialWorkspace(root: File) {
        val docs = File(root, "Documentos").apply { mkdirs() }
        File(root, "Projetos").apply { mkdirs() }
        File(root, "Importados").apply { mkdirs() }
        File(
            docs,
            "Bem_vindo_RAT_OS.txt"
        ).writeText(
            """
            RAT ANDROID OS — Workspace Local Real
            =====================================
            Todos os arquivos e pastas aqui são reais e gravados no armazenamento interno privado deste aplicativo.

            Você pode:
            • Criar novas pastas e notas de texto (.txt, .md, .json)
            • Editar, renomear, duplicar ou excluir arquivos
            • Importar documentos ou imagens reais do aparelho usando o seletor seguro do Android (sem exigir permissões amplas de armazenamento).
            """.trimIndent()
        )
        File(
            docs,
            "Arquitetura_Conceito.md"
        ).writeText(
            """
            # Especificação Conceitual RAT OS
            - Perfil Conceitual: 8 GB RAM / 250 GB Armazenamento
            - Hardware Real: Lido via Android ActivityManager e StatFs no Painel do Dispositivo.
            - Clima Real: Open-Meteo API somente quando disponível.
            """.trimIndent()
        )
    }

    private fun resolveSafe(relativePath: String): File {
        val rootCanonical = workspaceRoot.canonicalFile
        val target = if (relativePath.isBlank()) rootCanonical else File(rootCanonical, relativePath).canonicalFile
        require(target.path.startsWith(rootCanonical.path)) { "Caminho fora do workspace" }
        return target
    }

    suspend fun listDirectory(relativePath: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val dir = resolveSafe(relativePath)
        if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
        val rootPath = workspaceRoot.canonicalPath
        dir.listFiles().orEmpty().map { file ->
            val rel = file.canonicalPath.removePrefix(rootPath).trimStart(File.separatorChar)
            FileEntry(
                name = file.name,
                relativePath = rel,
                isDirectory = file.isDirectory,
                sizeBytes = if (file.isDirectory) file.listFiles()?.size?.toLong() ?: 0L else file.length(),
                lastModifiedMs = file.lastModified(),
                extension = if (file.isDirectory) "" else file.extension.lowercase(),
            )
        }
    }

    suspend fun createFolder(parentPath: String, name: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = sanitizeName(name)
            val parent = resolveSafe(parentPath)
            val target = File(parent, clean)
            require(!target.exists()) { "Já existe um item com este nome." }
            check(target.mkdirs()) { "Não foi possível criar a pasta." }
        }
    }

    suspend fun createOrUpdateTextFile(parentPath: String, fileName: String, content: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = sanitizeName(fileName)
                val finalName = if (clean.contains('.')) clean else "$clean.txt"
                val parent = resolveSafe(parentPath)
                if (!parent.exists()) parent.mkdirs()
                val target = File(parent, finalName)
                target.writeText(content)
                target.canonicalPath.removePrefix(workspaceRoot.canonicalPath).trimStart(File.separatorChar)
            }
        }

    suspend fun readTextFile(relativePath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = resolveSafe(relativePath)
            require(file.exists() && file.isFile) { "Arquivo não encontrado." }
            require(file.length() <= 512_000L) { "Arquivo muito grande para edição de texto inline." }
            file.readText()
        }
    }

    suspend fun deleteEntry(relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val target = resolveSafe(relativePath)
            require(target != workspaceRoot.canonicalFile) { "A pasta raiz não pode ser removida." }
            check(target.deleteRecursively()) { "Falha ao remover item." }
        }
    }

    suspend fun renameEntry(relativePath: String, newName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val target = resolveSafe(relativePath)
            val clean = sanitizeName(newName)
            val destination = File(target.parentFile ?: workspaceRoot, clean)
            require(!destination.exists()) { "Já existe um item com esse nome." }
            check(target.renameTo(destination)) { "Falha ao renomear." }
        }
    }

    suspend fun duplicateEntry(relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val src = resolveSafe(relativePath)
            require(src.isFile) { "Apenas arquivos podem ser duplicados." }
            val base = src.nameWithoutExtension
            val ext = if (src.extension.isNotBlank()) ".${src.extension}" else ""
            var index = 1
            var dst = File(src.parentFile, "${base}_copia$ext")
            while (dst.exists()) {
                index++
                dst = File(src.parentFile, "${base}_copia_$index$ext")
            }
            src.copyTo(dst)
            Unit
        }
    }

    suspend fun importFromUri(uri: Uri, targetFolderPath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: "importado_${System.currentTimeMillis()}"
            val clean = sanitizeName(displayName)
            val folder = resolveSafe(if (targetFolderPath.isBlank()) "Importados" else targetFolderPath)
            if (!folder.exists()) folder.mkdirs()
            val outFile = File(folder, clean)
            resolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Não foi possível ler o arquivo selecionado.")
            clean
        }
    }

    suspend fun getFileAbsolutePath(relativePath: String): String = withContext(Dispatchers.IO) {
        resolveSafe(relativePath).absolutePath
    }

    private fun sanitizeName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        require(cleaned.isNotBlank() && cleaned != "." && cleaned != "..") { "Nome inválido." }
        return cleaned.take(80)
    }
}
