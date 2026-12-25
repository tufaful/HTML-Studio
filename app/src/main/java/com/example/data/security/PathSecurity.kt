package com.example.data.security

import java.io.File
import java.io.IOException

/**
 * Security utilities enforcing strict path confinement, safe file naming,
 * and ZIP path traversal ("Zip Slip") + zip-bomb protection.
 */
object PathSecurity {
    const val MAX_ZIP_ENTRIES = 1000
    const val MAX_ZIP_TOTAL_BYTES = 80L * 1024L * 1024L // 80 MB
    const val MAX_ZIP_ENTRY_BYTES = 20L * 1024L * 1024L // 20 MB

    private val INVALID_NAME_REGEX = Regex("""[\\/:*?"<>|\u0000-\u001F]""")

    /**
     * Validates a single file or folder name segment (no slashes, no '..', no control chars).
     */
    fun isValidEntryName(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") return false
        if (trimmed.length > 180) return false
        return !INVALID_NAME_REGEX.containsMatchIn(trimmed)
    }

    /**
     * Sanitizes a relative path into forward-slash POSIX segments and rejects any
     * attempt at absolute paths, null bytes, or parent traversal ('..').
     */
    fun normalizeRelativePath(rawPath: String): String {
        val replaced = rawPath.replace('\\', '/').trim()
        if (replaced.contains('\u0000')) {
            throw SecurityException("Path contains invalid control character")
        }
        val stripped = replaced.trimStart('/')
        if (stripped.isEmpty()) {
            throw SecurityException("Path cannot be empty")
        }
        val segments = stripped.split('/').filter { it.isNotEmpty() && it != "." }
        if (segments.isEmpty()) {
            throw SecurityException("Path resolves to empty")
        }
        for (segment in segments) {
            if (segment == "..") {
                throw SecurityException("Parent directory traversal is not allowed: $rawPath")
            }
            if (INVALID_NAME_REGEX.containsMatchIn(segment)) {
                throw SecurityException("Invalid character in path segment: $segment")
            }
        }
        return segments.joinToString("/")
    }

    /**
     * Resolves a relative path safely inside [baseDir], throwing [SecurityException]
     * if the canonical path escapes [baseDir] boundary.
     */
    @Throws(SecurityException::class, IOException::class)
    fun resolveSafeChild(baseDir: File, relativePath: String): File {
        val normalized = normalizeRelativePath(relativePath)
        val canonicalBase = baseDir.canonicalFile
        val target = File(canonicalBase, normalized).canonicalFile
        val basePrefix = canonicalBase.path.let {
            if (it.endsWith(File.separator)) it else it + File.separator
        }
        if (target.path != canonicalBase.path && !target.path.startsWith(basePrefix)) {
            throw SecurityException("Resolved path escapes project root: $relativePath")
        }
        return target
    }

    /**
     * Validates that a raw ZIP entry name cannot escape [targetRoot] and returns the safe destination File.
     */
    @Throws(SecurityException::class, IOException::class)
    fun resolveSafeZipEntry(targetRoot: File, entryName: String): File {
        val normalized = normalizeRelativePath(entryName)
        return resolveSafeChild(targetRoot, normalized)
    }

    /**
     * Sanitizes a project title for safe export filenames.
     */
    fun sanitizeFileName(raw: String, fallback: String = "html_studio_project"): String {
        val cleaned = raw.trim()
            .replace(Regex("""[^a-zA-Z0-9._-]+"""), "_")
            .trim('_', '.')
        return cleaned.ifEmpty { fallback }.take(64)
    }

    /**
     * Returns MIME type for serving local project assets securely inside WebView.
     */
    fun mimeTypeFor(path: String): String {
        return when (path.substringAfterLast('.', "").lowercase()) {
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js", "mjs", "cjs" -> "application/javascript"
            "json", "webmanifest" -> "application/json"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "ico" -> "image/x-icon"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            "otf" -> "font/otf"
            "md", "txt" -> "text/plain"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "xml" -> "application/xml"
            else -> "application/octet-stream"
        }
    }
}
