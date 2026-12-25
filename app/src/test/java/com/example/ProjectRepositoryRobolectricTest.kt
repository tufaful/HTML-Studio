package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.HtmlStudioDatabase
import com.example.data.model.ProjectMode
import com.example.data.model.ProjectTemplates
import com.example.data.repo.ProjectRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProjectRepositoryRobolectricTest {

    private lateinit var db: HtmlStudioDatabase
    private lateinit var repo: ProjectRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HtmlStudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ProjectRepository(context, db.projectDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `multi-file project CRUD, recovery drafts, and ZIP roundtrip preserve structure`() = runTest {
        val project = repo.createProjectFromTemplate("Portfolio Test", ProjectTemplates.findById("web_trio"))
        val tree = repo.listProjectTree(project.id)
        assertTrue(tree.any { it.relativePath == "index.html" })
        assertTrue(tree.any { it.relativePath == "css/style.css" })
        assertTrue(tree.any { it.relativePath == "js/app.js" })

        // Recovery draft persistence
        repo.saveRecoveryDraft(project.id, "index.html", "<h1>Recovered</h1>")
        val drafts = repo.getRecoveryDrafts(project.id)
        assertEquals("<h1>Recovered</h1>", drafts["index.html"])

        // Saving clears draft atomically
        repo.writeFileText(project.id, "index.html", "<h1>Saved</h1>")
        assertTrue(repo.getRecoveryDrafts(project.id).isEmpty())
        assertEquals("<h1>Saved</h1>", repo.readFileText(project.id, "index.html"))

        // ZIP Export -> Import roundtrip preserves relative paths
        val zipBytes = ByteArrayOutputStream().also { out ->
            repo.exportProjectZipToStream(project.id, out)
        }.toByteArray()
        val imported = repo.importZipFromStream(ByteArrayInputStream(zipBytes), "Restored Site")
        val importedTree = repo.listProjectTree(imported.id)
        assertTrue(importedTree.any { it.relativePath == "css/style.css" })
        assertEquals("<h1>Saved</h1>", repo.readFileText(imported.id, "index.html"))

        // Rename / copy / delete file
        repo.createFile(project.id, "notes.md", "# Hello")
        repo.copyEntry(project.id, "notes.md", "docs/notes_copy.md")
        repo.renameEntry(project.id, "notes.md", "docs/notes.md")
        val updatedTree = repo.listProjectTree(project.id)
        assertTrue(updatedTree.any { it.relativePath == "docs/notes.md" })
        assertTrue(updatedTree.any { it.relativePath == "docs/notes_copy.md" })
        repo.deleteEntry(project.id, "docs/notes_copy.md")
        assertTrue(repo.computeStorageStats().projectCount == 2)
    }

    @Test
    fun `malicious zip with path traversal is rejected and cleaned up`() = runTest {
        val maliciousZip = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zos ->
                zos.putNextEntry(ZipEntry("../../outside.txt"))
                zos.write("pwn".toByteArray())
                zos.closeEntry()
            }
        }.toByteArray()

        try {
            repo.importZipFromStream(ByteArrayInputStream(maliciousZip), "Evil ZIP")
            fail("Expected SecurityException for Zip Slip entry")
        } catch (_: SecurityException) {
            assertEquals(0, repo.computeStorageStats().projectCount)
        }
    }

    @Test
    fun `single file project mode creates index html`() = runTest {
        val proj = repo.createBlankProject("Scratchpad", ProjectMode.SINGLE_FILE)
        val tree = repo.listProjectTree(proj.id)
        assertEquals(1, tree.count { !it.isDirectory })
        assertEquals("index.html", tree.first().relativePath)
    }

    @Test
    fun `rename and delete keep entryFile, recent files, and recovery drafts in sync`() = runTest {
        val project = repo.createProjectFromTemplate("Initial Name", ProjectTemplates.findById("web_trio"))
        repo.recordRecentFile(project, "index.html")
        repo.recordRecentFile(project, "js/app.js")
        repo.saveRecoveryDraft(project.id, "index.html", "<h1>Draft</h1>")
        repo.saveRecoveryDraft(project.id, "js/app.js", "console.log(1);")

        // Rename project updates recent files projectName
        repo.renameProject(project.id, "Renamed Site")
        val afterProjRename = db.projectDao().getRecentFilesForProject(project.id)
        assertTrue(afterProjRename.isNotEmpty())
        assertTrue(afterProjRename.all { it.projectName == "Renamed Site" })

        // Rename entry file updates project.entryFile, recent_files, and recovery_drafts
        repo.renameEntry(project.id, "index.html", "home.html")
        assertEquals("home.html", repo.getProject(project.id)?.entryFile)
        assertTrue(db.projectDao().getRecentFilesForProject(project.id).any { it.relativePath == "home.html" })
        assertEquals("<h1>Draft</h1>", repo.getRecoveryDrafts(project.id)["home.html"])

        // Rename folder remaps nested recent files and drafts
        repo.renameEntry(project.id, "js", "scripts")
        assertTrue(db.projectDao().getRecentFilesForProject(project.id).any { it.relativePath == "scripts/app.js" })
        assertEquals("console.log(1);", repo.getRecoveryDrafts(project.id)["scripts/app.js"])

        // Deleting folder clears nested drafts and recent files
        repo.deleteEntry(project.id, "scripts")
        assertTrue(db.projectDao().getRecentFilesForProject(project.id).none { it.relativePath.startsWith("scripts/") })
        assertTrue(repo.getRecoveryDrafts(project.id).keys.none { it.startsWith("scripts/") })
    }

    @Test
    fun `generateUniqueFileName appends numeric suffixes on collisions`() = runTest {
        val project = repo.createBlankProject("Assets Test", ProjectMode.MULTI_FILE)
        val rootDir = repo.projectDir(project.id)
        val assetsDir = java.io.File(rootDir, "assets").apply { mkdirs() }
        java.io.File(assetsDir, "logo.png").writeBytes(byteArrayOf(1, 2, 3))
        assertEquals("logo_1.png", repo.generateUniqueFileName(rootDir, "assets", "logo.png"))
        java.io.File(assetsDir, "logo_1.png").writeBytes(byteArrayOf(1, 2, 3))
        assertEquals("logo_2.png", repo.generateUniqueFileName(rootDir, "assets", "logo.png"))
    }

    @Test
    fun `zip import preserves original top-level wrapper folder structure`() = runTest {
        val wrappedZip = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zos ->
                zos.putNextEntry(ZipEntry("wrapper/index.html"))
                zos.write("<h1>Wrapped</h1>".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("wrapper/css/style.css"))
                zos.write("body{}".toByteArray())
                zos.closeEntry()
            }
        }.toByteArray()

        val imported = repo.importZipFromStream(ByteArrayInputStream(wrappedZip), "Wrapped Site")
        val paths = repo.listProjectTree(imported.id).map { it.relativePath }
        assertTrue(paths.contains("wrapper/index.html"))
        assertTrue(paths.contains("wrapper/css/style.css"))
    }

    @Test
    fun `computeStorageStats calculates database bytes without crashing`() = runTest {
        repo.createBlankProject("Stats Project", ProjectMode.MULTI_FILE)
        val stats = repo.computeStorageStats()
        assertEquals(1, stats.projectCount)
        assertTrue(stats.databaseBytes >= 0L)
    }

    @Test
    fun `deleteEntry updates entryFile when entry HTML or parent folder is deleted`() = runTest {
        val project = repo.createBlankProject("Entry Sync", ProjectMode.MULTI_FILE)
        repo.createFile(project.id, "pages/start.html", "<h1>Start</h1>")
        repo.createFile(project.id, "about.html", "<h1>About</h1>")
        repo.renameEntry(project.id, "index.html", "pages/home.html")
        assertEquals("pages/home.html", repo.getProject(project.id)?.entryFile)

        // Deleting folder containing entryFile updates entryFile to remaining HTML
        repo.deleteEntry(project.id, "pages")
        assertEquals("about.html", repo.getProject(project.id)?.entryFile)

        // writeFileText normalizes leading slashes and matches draft keys
        repo.saveRecoveryDraft(project.id, "/about.html", "<h1>Draft About</h1>")
        assertEquals("<h1>Draft About</h1>", repo.getRecoveryDrafts(project.id)["about.html"])
        repo.writeFileText(project.id, "/about.html", "<h1>Saved About</h1>")
        assertTrue(repo.getRecoveryDrafts(project.id).isEmpty())
    }
}
