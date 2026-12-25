package com.example.data.repo

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.db.ProjectDao
import com.example.data.db.ProjectEntity
import com.example.data.db.RecentFileEntity
import com.example.data.db.RecoveryDraftEntity
import com.example.data.model.FileNode
import com.example.data.model.ProjectMode
import com.example.data.model.ProjectTemplates
import com.example.data.model.StorageStats
import com.example.data.model.TemplateSpec
import com.example.data.security.PathSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ProjectRepository(
    private val context: Context,
    private val dao: ProjectDao
) {
    val projectsRoot: File by lazy {
        File(context.filesDir, "projects").apply { mkdirs() }
    }

    val exportsCacheDir: File by lazy {
        File(context.cacheDir, "exports").apply { mkdirs() }
    }

    val projects: Flow<List<ProjectEntity>> = dao.observeProjects()
    val recentFiles: Flow<List<RecentFileEntity>> = dao.observeRecentFiles()

    fun projectDir(projectId: String): File {
        return PathSecurity.resolveSafeChild(projectsRoot, projectId)
    }

    /**
     * Seeds a starter multi-file sample project on first launch so the workspace feels alive.
     */
    suspend fun seedWelcomeProjectIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.countProjects() == 0) {
            createProjectFromTemplate(
                name = "Liquid Glass Demo",
                template = ProjectTemplates.findById("web_trio")
            )
        }
    }

    suspend fun getProject(projectId: String): ProjectEntity? = withContext(Dispatchers.IO) {
        dao.getProjectById(projectId)
    }

    suspend fun createProjectFromTemplate(
        name: String,
        template: TemplateSpec
    ): ProjectEntity = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val root = projectDir(id).apply { mkdirs() }
        template.files.forEach { (relPath, content) ->
            writeAtomicText(PathSecurity.resolveSafeChild(root, relPath), content)
        }
        val entity = ProjectEntity(
            id = id,
            name = name.trim().ifEmpty { template.title },
            description = template.subtitle,
            mode = template.mode.name,
            entryFile = template.entryFile,
            templateId = template.id
        )
        dao.upsertProject(entity)
        entity
    }

    suspend fun createBlankProject(
        name: String,
        mode: ProjectMode
    ): ProjectEntity = withContext(Dispatchers.IO) {
        val templateId = if (mode == ProjectMode.SINGLE_FILE) "blank" else "web_trio"
        createProjectFromTemplate(name, ProjectTemplates.findById(templateId))
    }

    suspend fun renameProject(projectId: String, newName: String) = withContext(Dispatchers.IO) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.renameProject(projectId, trimmed)
            dao.updateRecentFilesProjectName(projectId, trimmed)
        }
    }

    suspend fun duplicateProjectAs(projectId: String, newName: String): ProjectEntity? =
        withContext(Dispatchers.IO) {
            val source = dao.getProjectById(projectId) ?: return@withContext null
            val sourceDir = projectDir(projectId)
            val newId = UUID.randomUUID().toString()
            val targetDir = projectDir(newId).apply { mkdirs() }
            if (sourceDir.exists()) {
                sourceDir.copyRecursively(targetDir, overwrite = true)
            }
            val copy = source.copy(
                id = newId,
                name = newName.trim().ifEmpty { "${source.name} Copy" },
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertProject(copy)
            copy
        }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        dao.deleteDraftsForProject(projectId)
        dao.deleteRecentFilesForProject(projectId)
        dao.deleteProjectById(projectId)
        val dir = projectDir(projectId)
        if (dir.exists()) dir.deleteRecursively()
    }

    suspend fun listProjectTree(projectId: String): List<FileNode> = withContext(Dispatchers.IO) {
        val root = projectDir(projectId)
        if (!root.exists()) return@withContext emptyList()
        val result = mutableListOf<FileNode>()
        fun walk(dir: File, depth: Int) {
            val children = dir.listFiles()?.sortedWith(
                compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() }
            ) ?: return
            for (child in children) {
                val rel = child.relativeTo(root).path.replace(File.separatorChar, '/')
                result.add(
                    FileNode(
                        relativePath = rel,
                        name = child.name,
                        isDirectory = child.isDirectory,
                        sizeBytes = if (child.isFile) child.length() else 0L,
                        lastModified = child.lastModified(),
                        depth = depth
                    )
                )
                if (child.isDirectory) walk(child, depth + 1)
            }
        }
        walk(root, 0)
        result
    }

    suspend fun readFileText(projectId: String, relativePath: String): String =
        withContext(Dispatchers.IO) {
            val file = PathSecurity.resolveSafeChild(projectDir(projectId), relativePath)
            if (!file.exists()) return@withContext ""
            file.readText(Charsets.UTF_8)
        }

    suspend fun readAllTextFiles(projectId: String): Map<String, String> =
        withContext(Dispatchers.IO) {
            val root = projectDir(projectId)
            if (!root.exists()) return@withContext emptyMap()
            val map = mutableMapOf<String, String>()
            root.walkTopDown().filter { it.isFile }.forEach { f ->
                val rel = f.relativeTo(root).path.replace(File.separatorChar, '/')
                val node = FileNode(rel, f.name, false, f.length(), f.lastModified(), 0)
                if (node.isEditableText && f.length() <= 512_000L) {
                    runCatching { map[rel] = f.readText(Charsets.UTF_8) }
                }
            }
            map
        }

    suspend fun writeFileText(
        projectId: String,
        relativePath: String,
        content: String
    ) = withContext(Dispatchers.IO) {
        val norm = PathSecurity.normalizeRelativePath(relativePath)
        val file = PathSecurity.resolveSafeChild(projectDir(projectId), norm)
        writeAtomicText(file, content)
        dao.touchProject(projectId)
        dao.deleteDraft("$projectId::$norm")
    }

    suspend fun createFile(
        projectId: String,
        relativePath: String,
        initialContent: String = ""
    ) = withContext(Dispatchers.IO) {
        val file = PathSecurity.resolveSafeChild(projectDir(projectId), relativePath)
        if (file.exists()) throw IOException("File already exists: $relativePath")
        writeAtomicText(file, initialContent)
        dao.touchProject(projectId)
    }

    suspend fun createFolder(projectId: String, relativePath: String) =
        withContext(Dispatchers.IO) {
            val dir = PathSecurity.resolveSafeChild(projectDir(projectId), relativePath)
            if (!dir.exists() && !dir.mkdirs()) {
                throw IOException("Could not create folder: $relativePath")
            }
            dao.touchProject(projectId)
        }

    suspend fun renameEntry(
        projectId: String,
        oldRelativePath: String,
        newRelativePath: String
    ) = withContext(Dispatchers.IO) {
        val root = projectDir(projectId)
        val oldNorm = PathSecurity.normalizeRelativePath(oldRelativePath)
        val newNorm = PathSecurity.normalizeRelativePath(newRelativePath)
        val oldFile = PathSecurity.resolveSafeChild(root, oldNorm)
        val newFile = PathSecurity.resolveSafeChild(root, newNorm)
        if (!oldFile.exists()) throw IOException("Source does not exist.")
        if (newFile.exists()) throw IOException("Target already exists.")
        newFile.parentFile?.mkdirs()
        if (!oldFile.renameTo(newFile)) {
            oldFile.copyRecursively(newFile, overwrite = false)
            oldFile.deleteRecursively()
        }

        // Sync project entryFile if the entry file or its parent folder moved/renamed
        val project = dao.getProjectById(projectId)
        if (project != null) {
            val mappedEntry = remapPathPrefix(project.entryFile, oldNorm, newNorm)
            if (mappedEntry != project.entryFile) {
                dao.updateProjectEntryFile(projectId, mappedEntry)
            }
        }

        // Sync recent_files entries
        val recentList = dao.getRecentFilesForProject(projectId)
        recentList.forEach { entry ->
            val remapped = remapPathPrefix(entry.relativePath, oldNorm, newNorm)
            if (remapped != entry.relativePath) {
                dao.deleteRecentFile(entry.compositeKey)
                dao.upsertRecentFile(
                    entry.copy(
                        compositeKey = "$projectId::$remapped",
                        relativePath = remapped,
                        fileName = remapped.substringAfterLast('/'),
                        projectName = project?.name ?: entry.projectName
                    )
                )
            }
        }

        // Sync recovery_drafts entries
        val drafts = dao.getDraftsForProject(projectId)
        drafts.forEach { draft ->
            val remapped = remapPathPrefix(draft.relativePath, oldNorm, newNorm)
            if (remapped != draft.relativePath) {
                dao.deleteDraft(draft.compositeKey)
                dao.upsertDraft(
                    draft.copy(
                        compositeKey = "$projectId::$remapped",
                        relativePath = remapped
                    )
                )
            }
        }

        dao.touchProject(projectId)
    }

    suspend fun copyEntry(
        projectId: String,
        sourceRelativePath: String,
        destRelativePath: String
    ) = withContext(Dispatchers.IO) {
        val root = projectDir(projectId)
        val src = PathSecurity.resolveSafeChild(root, sourceRelativePath)
        val dst = PathSecurity.resolveSafeChild(root, destRelativePath)
        if (!src.exists()) throw IOException("Source does not exist.")
        dst.parentFile?.mkdirs()
        src.copyRecursively(dst, overwrite = true)
        dao.touchProject(projectId)
    }

    suspend fun deleteEntry(projectId: String, relativePath: String) = withContext(Dispatchers.IO) {
        val norm = PathSecurity.normalizeRelativePath(relativePath)
        val root = projectDir(projectId)
        val target = PathSecurity.resolveSafeChild(root, norm)
        if (target.exists()) {
            target.deleteRecursively()
        }
        val prefixLike = "$norm/%"
        dao.deleteDraftsByPrefix(projectId, norm, prefixLike)
        dao.deleteRecentFilesByPrefix(projectId, norm, prefixLike)
        val project = dao.getProjectById(projectId)
        if (project != null && (project.entryFile == norm || project.entryFile.startsWith("$norm/"))) {
            val nextEntry = findBestEntryFile(root)
            dao.updateProjectEntryFile(projectId, nextEntry)
        }
        dao.touchProject(projectId)
    }

    private fun remapPathPrefix(path: String, oldPrefix: String, newPrefix: String): String {
        return when {
            path == oldPrefix -> newPrefix
            path.startsWith("$oldPrefix/") -> "$newPrefix/${path.removePrefix("$oldPrefix/")}"
            else -> path
        }
    }

    suspend fun recordRecentFile(project: ProjectEntity, relativePath: String) =
        withContext(Dispatchers.IO) {
            val norm = PathSecurity.normalizeRelativePath(relativePath)
            dao.upsertRecentFile(
                RecentFileEntity(
                    compositeKey = "${project.id}::$norm",
                    projectId = project.id,
                    projectName = project.name,
                    relativePath = norm,
                    fileName = norm.substringAfterLast('/')
                )
            )
        }

    // --- Crash recovery drafts ---
    suspend fun saveRecoveryDraft(projectId: String, relativePath: String, content: String) =
        withContext(Dispatchers.IO) {
            val norm = PathSecurity.normalizeRelativePath(relativePath)
            dao.upsertDraft(
                RecoveryDraftEntity(
                    compositeKey = "$projectId::$norm",
                    projectId = projectId,
                    relativePath = norm,
                    content = content
                )
            )
        }

    suspend fun getRecoveryDrafts(projectId: String): Map<String, String> =
        withContext(Dispatchers.IO) {
            dao.getDraftsForProject(projectId).associate { it.relativePath to it.content }
        }

    suspend fun clearRecoveryDraft(projectId: String, relativePath: String) =
        withContext(Dispatchers.IO) {
            val norm = PathSecurity.normalizeRelativePath(relativePath)
            dao.deleteDraft("$projectId::$norm")
        }

    // --- Storage metrics ---
    suspend fun computeStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val count = dao.countProjects()
        var files = 0
        var bytes = 0L
        projectsRoot.walkTopDown().filter { it.isFile }.forEach {
            files++
            bytes += it.length()
        }
        var cacheBytes = 0L
        exportsCacheDir.walkTopDown().filter { it.isFile }.forEach {
            cacheBytes += it.length()
        }
        val dbFile = context.getDatabasePath("html_studio.db")
        val dbBytes = listOf(
            dbFile,
            File(dbFile.path + "-wal"),
            File(dbFile.path + "-shm")
        ).filter { it.exists() && it.isFile }.sumOf { it.length() }
        StorageStats(
            projectCount = count,
            totalFiles = files,
            totalBytes = bytes,
            cacheBytes = cacheBytes,
            databaseBytes = dbBytes
        )
    }

    suspend fun clearExportCache() = withContext(Dispatchers.IO) {
        if (exportsCacheDir.exists()) {
            exportsCacheDir.deleteRecursively()
            exportsCacheDir.mkdirs()
        }
    }

    // --- SAF Import / Export / ZIP Security ---
    suspend fun importHtmlFromUri(uri: Uri): ProjectEntity = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri) ?: "imported.html"
        val baseTitle = displayName.substringBeforeLast('.').ifBlank { "Imported HTML" }
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IOException("Unable to read selected HTML file.")
        val id = UUID.randomUUID().toString()
        val root = projectDir(id).apply { mkdirs() }
        writeAtomicText(PathSecurity.resolveSafeChild(root, "index.html"), text)
        val entity = ProjectEntity(
            id = id,
            name = baseTitle,
            description = "Imported from $displayName",
            mode = ProjectMode.SINGLE_FILE.name,
            entryFile = "index.html",
            templateId = "imported"
        )
        dao.upsertProject(entity)
        entity
    }

    data class AssetConflictInfo(
        val targetFolder: String,
        val uri: Uri,
        val existingPath: String,
        val suggestedName: String
    )

    suspend fun checkAssetConflict(
        projectId: String,
        targetFolder: String,
        uri: Uri
    ): AssetConflictInfo? = withContext(Dispatchers.IO) {
        val rawName = resolveDisplayName(uri) ?: "asset_${System.currentTimeMillis()}"
        val safeName = PathSecurity.sanitizeFileName(rawName, "asset.bin")
        val folder = targetFolder.trim('/')
        val relPath = if (folder.isBlank()) safeName else "$folder/$safeName"
        val dest = PathSecurity.resolveSafeChild(projectDir(projectId), relPath)
        if (!dest.exists()) return@withContext null
        val suggested = generateUniqueFileName(projectDir(projectId), folder, safeName)
        AssetConflictInfo(
            targetFolder = targetFolder,
            uri = uri,
            existingPath = relPath,
            suggestedName = suggested
        )
    }

    fun generateUniqueFileName(rootDir: File, folder: String, fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var counter = 1
        while (counter < 10_000) {
            val candidate = "${base}_$counter$ext"
            val rel = if (folder.isBlank()) candidate else "$folder/$candidate"
            val f = runCatching { PathSecurity.resolveSafeChild(rootDir, rel) }.getOrNull()
            if (f == null || !f.exists()) return candidate
            counter++
        }
        return "${base}_${System.currentTimeMillis()}$ext"
    }

    suspend fun importAssetFromUri(
        projectId: String,
        targetFolder: String,
        uri: Uri,
        fileNameOverride: String? = null
    ): String = withContext(Dispatchers.IO) {
        val rawName = fileNameOverride ?: resolveDisplayName(uri) ?: "asset_${System.currentTimeMillis()}"
        val safeName = PathSecurity.sanitizeFileName(rawName, "asset.bin")
        val relPath = if (targetFolder.isBlank()) safeName else "${targetFolder.trim('/')}/$safeName"
        val dest = PathSecurity.resolveSafeChild(projectDir(projectId), relPath)
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, "${dest.name}.${System.nanoTime()}.tmp")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tmp).use { output -> input.copyTo(output) }
        } ?: throw IOException("Unable to read selected asset.")
        replaceAtomically(tmp, dest)
        dao.touchProject(projectId)
        relPath
    }

    suspend fun importZipFromUri(uri: Uri): ProjectEntity = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri) ?: "imported_project.zip"
        val projectTitle = displayName.substringBeforeLast('.').ifBlank { "Imported Project" }
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open ZIP archive.")
        stream.use { importZipFromStream(it, projectTitle) }
    }

    /**
     * Extracts a ZIP stream into a new project folder with strict Zip Slip and Zip Bomb protection.
     */
    suspend fun importZipFromStream(inputStream: InputStream, projectTitle: String): ProjectEntity =
        withContext(Dispatchers.IO) {
            val id = UUID.randomUUID().toString()
            val root = projectDir(id).apply { mkdirs() }
            try {
                var entryCount = 0
                var totalBytes = 0L
                val buffer = ByteArray(8192)
                ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
                    var entry: ZipEntry? = zis.nextEntry
                    while (entry != null) {
                        entryCount++
                        if (entryCount > PathSecurity.MAX_ZIP_ENTRIES) {
                            throw SecurityException("ZIP archive exceeds maximum allowed file count.")
                        }
                        val target = PathSecurity.resolveSafeZipEntry(root, entry.name)
                        if (entry.isDirectory) {
                            target.mkdirs()
                        } else {
                            target.parentFile?.mkdirs()
                            var entryBytes = 0L
                            BufferedOutputStream(FileOutputStream(target)).use { out ->
                                var read = zis.read(buffer)
                                while (read != -1) {
                                    entryBytes += read
                                    totalBytes += read
                                    if (entryBytes > PathSecurity.MAX_ZIP_ENTRY_BYTES ||
                                        totalBytes > PathSecurity.MAX_ZIP_TOTAL_BYTES
                                    ) {
                                        throw SecurityException("ZIP archive exceeds safe uncompressed size limit.")
                                    }
                                    out.write(buffer, 0, read)
                                    read = zis.read(buffer)
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                val entryFile = findBestEntryFile(root)
                val entity = ProjectEntity(
                    id = id,
                    name = projectTitle.trim().ifEmpty { "Imported Project" },
                    description = "Imported ZIP ($entryCount entries)",
                    mode = ProjectMode.MULTI_FILE.name,
                    entryFile = entryFile,
                    templateId = "zip"
                )
                dao.upsertProject(entity)
                entity
            } catch (ex: Exception) {
                root.deleteRecursively()
                throw ex
            }
        }

    suspend fun exportProjectZipToStream(projectId: String, outputStream: OutputStream) =
        withContext(Dispatchers.IO) {
            val root = projectDir(projectId)
            if (!root.exists()) throw IOException("Project directory not found.")
            ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
                root.walkTopDown().filter { it.isFile }.forEach { file ->
                    val rel = file.relativeTo(root).path.replace(File.separatorChar, '/')
                    zos.putNextEntry(ZipEntry(rel))
                    FileInputStream(file).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }

    suspend fun exportProjectZipToCache(project: ProjectEntity): File = withContext(Dispatchers.IO) {
        val safeName = PathSecurity.sanitizeFileName(project.name)
        val outFile = File(exportsCacheDir, "${safeName}.zip")
        FileOutputStream(outFile).use { exportProjectZipToStream(project.id, it) }
        outFile
    }

    suspend fun exportTextToUri(uri: Uri, content: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IOException("Unable to open destination file.")
    }

    suspend fun exportZipToUri(projectId: String, uri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            exportProjectZipToStream(projectId, out)
        } ?: throw IOException("Unable to open destination ZIP.")
    }

    private fun findBestEntryFile(root: File): String {
        val htmlFiles = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in setOf("html", "htm") }
            .map { it.relativeTo(root).path.replace(File.separatorChar, '/') }
            .toList()
        return htmlFiles.firstOrNull { it.equals("index.html", true) }
            ?: htmlFiles.firstOrNull { it.endsWith("/index.html", true) }
            ?: htmlFiles.firstOrNull()
            ?: "index.html"
    }

    private fun writeAtomicText(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.${System.nanoTime()}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        replaceAtomically(tmp, target)
    }

    private fun replaceAtomically(tmp: File, target: File) {
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }
}
