package com.example.data.model

enum class ProjectMode {
    SINGLE_FILE,
    MULTI_FILE
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AccentPreset(val label: String, val hex: String, val colorLong: Long) {
    OCEAN_BLUE("Ocean Blue", "#0A84FF", 0xFF0A84FF),
    INDIGO_GLASS("Indigo", "#5E5CE6", 0xFF5E5CE6),
    CYAN_PRISM("Cyan", "#06B6D4", 0xFF06B6D4),
    EMERALD_MINT("Emerald", "#10B981", 0xFF10B981),
    SUNSET_AMBER("Amber", "#F59E0B", 0xFFF59E0B),
    ROSE_QUARTZ("Rose", "#F43F5E", 0xFFF43F5E)
}

enum class ViewportPreset(val label: String, val widthDp: Int?, val heightDp: Int?) {
    FULL("Responsive", null, null),
    MOBILE("Mobile 390×844", 390, 844),
    TABLET("Tablet 768×1024", 768, 1024),
    DESKTOP("Desktop 1280×800", 1280, 800),
    CUSTOM("Custom", 412, 915)
}

enum class ConsoleLevel {
    LOG,
    INFO,
    WARN,
    ERROR,
    COMMAND,
    RESULT
}

enum class DiagnosticSeverity {
    ERROR,
    WARNING,
    INFO
}

enum class DiagnosticCategory(val label: String) {
    SYNTAX("Syntax Check"),
    ACCESSIBILITY("Accessibility"),
    ASSETS("Asset & Path")
}

data class FileNode(
    val relativePath: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val depth: Int
) {
    val extension: String
        get() = name.substringAfterLast('.', "").lowercase()

    val language: String
        get() = when (extension) {
            "html", "htm", "svg", "xml" -> "html"
            "css", "scss" -> "css"
            "js", "mjs", "cjs", "jsx", "ts" -> "javascript"
            "json" -> "json"
            "md", "markdown" -> "markdown"
            else -> "html"
        }

    val isEditableText: Boolean
        get() = !isDirectory && extension in setOf(
            "html", "htm", "css", "scss", "js", "mjs", "cjs", "jsx", "ts",
            "json", "md", "markdown", "txt", "svg", "xml", "webmanifest"
        )

    val isImage: Boolean
        get() = !isDirectory && extension in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "svg", "ico")

    val isFont: Boolean
        get() = !isDirectory && extension in setOf("ttf", "otf", "woff", "woff2")
}

data class EditorTab(
    val relativePath: String,
    val name: String,
    val language: String,
    val content: String,
    val isDirty: Boolean = false,
    val cursorLine: Int = 1,
    val cursorCol: Int = 1,
    val selectionCount: Int = 1
)

data class ConsoleEntry(
    val id: Long,
    val level: ConsoleLevel,
    val message: String,
    val source: String = "",
    val line: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

data class DiagnosticItem(
    val filePath: String,
    val line: Int,
    val column: Int = 1,
    val severity: DiagnosticSeverity,
    val category: DiagnosticCategory,
    val message: String
)

data class StorageStats(
    val projectCount: Int = 0,
    val totalFiles: Int = 0,
    val totalBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val databaseBytes: Long = 0L
)

data class TemplateSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val mode: ProjectMode,
    val usesCdn: Boolean = false,
    val entryFile: String = "index.html",
    val files: Map<String, String>
)
