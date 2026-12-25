package com.example

import com.example.data.security.PathSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PathSecurityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `valid entry names are accepted`() {
        assertTrue(PathSecurity.isValidEntryName("index.html"))
        assertTrue(PathSecurity.isValidEntryName("app-main.v2.js"))
        assertTrue(PathSecurity.isValidEntryName("style.min.css"))
    }

    @Test
    fun `invalid entry names are rejected`() {
        assertFalse(PathSecurity.isValidEntryName(""))
        assertFalse(PathSecurity.isValidEntryName("."))
        assertFalse(PathSecurity.isValidEntryName(".."))
        assertFalse(PathSecurity.isValidEntryName("a/b.html"))
        assertFalse(PathSecurity.isValidEntryName("bad\\name.js"))
        assertFalse(PathSecurity.isValidEntryName("file\u0000.html"))
    }

    @Test
    fun `normalizeRelativePath strips leading slash and rejects traversal`() {
        assertEquals("css/style.css", PathSecurity.normalizeRelativePath("/css/style.css"))
        assertEquals("assets/img/logo.png", PathSecurity.normalizeRelativePath("assets\\img\\logo.png"))
    }

    @Test(expected = SecurityException::class)
    fun `zip slip traversal is blocked`() {
        val root = tempFolder.newFolder("project")
        PathSecurity.resolveSafeZipEntry(root, "../../evil.sh")
    }

    @Test(expected = SecurityException::class)
    fun `nested traversal is blocked`() {
        val root = tempFolder.newFolder("project2")
        PathSecurity.resolveSafeChild(root, "assets/../../../etc/passwd")
    }

    @Test
    fun `safe relative paths stay confined inside baseDir`() {
        val root = tempFolder.newFolder("project3")
        val target = PathSecurity.resolveSafeChild(root, "js/app.js")
        assertTrue(target.canonicalPath.startsWith(root.canonicalPath + java.io.File.separator))
    }

    @Test
    fun `mimeTypeFor maps web assets accurately`() {
        assertEquals("text/html", PathSecurity.mimeTypeFor("index.html"))
        assertEquals("text/css", PathSecurity.mimeTypeFor("css/app.css"))
        assertEquals("application/javascript", PathSecurity.mimeTypeFor("js/main.mjs"))
        assertEquals("image/svg+xml", PathSecurity.mimeTypeFor("logo.svg"))
        assertEquals("font/woff2", PathSecurity.mimeTypeFor("font.woff2"))
        assertEquals("audio/wav", PathSecurity.mimeTypeFor("audio/sfx.wav"))
        assertEquals("audio/ogg", PathSecurity.mimeTypeFor("audio/theme.ogg"))
        assertEquals("video/webm", PathSecurity.mimeTypeFor("video/clip.webm"))
    }
}
