package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.HtmlStudioDatabase
import com.example.data.model.ProjectTemplates
import com.example.data.prefs.StudioSettings
import com.example.data.repo.ProjectRepository
import com.example.ui.viewmodel.EditorCommand
import com.example.ui.viewmodel.EditorEngineType
import com.example.ui.viewmodel.IdeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IdeMultiFileWorkflowRobolectricTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: HtmlStudioDatabase
    private lateinit var repo: ProjectRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HtmlStudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ProjectRepository(context, db.projectDao())
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun awaitCondition(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
        withContext(Dispatchers.Default) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (!predicate() && System.currentTimeMillis() < deadline) {
                delay(15L)
            }
        }
        assertTrue("Condition timed out after ${timeoutMs}ms", predicate())
    }

    @Test
    fun `opening, editing, switching, reordering, and closing multiple HTML CSS JS tabs works cleanly`() = runTest {
        val project = repo.createProjectFromTemplate("Multi Test", ProjectTemplates.findById("web_trio"))
        val vm = IdeViewModel(project.id, repo)
        // Disable debounced auto-save so slow CI runs don't clear isDirty before unsavedOverrides() is asserted
        vm.updateSettings(StudioSettings(autoSave = false))

        val emittedCommands = CopyOnWriteArrayList<EditorCommand>()
        val collectJob = backgroundScope.launch(testDispatcher) {
            vm.commands.collect { emittedCommands.add(it) }
        }

        // Initial load opens index.html as active and pre-loads CSS/JS/README tabs
        awaitCondition { vm.uiState.value.activeTabPath == "index.html" }
        assertEquals(
            listOf("index.html", "css/style.css", "js/app.js", "README.md"),
            vm.uiState.value.tabs.map { it.relativePath }
        )

        // Create a second HTML page and switch across all 5 tabs
        vm.createNewFile("about.html")
        awaitCondition { vm.uiState.value.activeTabPath == "about.html" }
        vm.openFile("css/style.css")
        awaitCondition { vm.uiState.value.activeTabPath == "css/style.css" }
        vm.openFile("js/app.js")
        awaitCondition { vm.uiState.value.activeTabPath == "js/app.js" }
        vm.openFile("index.html")
        awaitCondition { vm.uiState.value.activeTabPath == "index.html" }

        val openPaths = vm.uiState.value.tabs.map { it.relativePath }
        assertEquals(listOf("index.html", "css/style.css", "js/app.js", "README.md", "about.html"), openPaths)

        // Edit multiple files simultaneously and keep independent dirty states & preview overrides
        vm.onEditorContentChanged("<h1>Home Updated</h1>")
        vm.openFile("about.html")
        awaitCondition { vm.uiState.value.activeTabPath == "about.html" }
        assertEquals("about.html", vm.uiState.value.activePreviewEntry)
        vm.onEditorContentChanged("<h1>About Updated</h1>")

        vm.openFile("css/style.css")
        awaitCondition { vm.uiState.value.activeTabPath == "css/style.css" }
        // Non-HTML tab falls back to project entryFile for preview
        assertEquals("index.html", vm.uiState.value.activePreviewEntry)
        vm.onEditorContentChanged("body { background: #fff; }")

        val overrides = vm.unsavedOverrides()
        assertEquals("<h1>Home Updated</h1>", overrides["index.html"])
        assertEquals("<h1>About Updated</h1>", overrides["about.html"])
        assertEquals("body { background: #fff; }", overrides["css/style.css"])
        assertFalse(overrides.containsKey("js/app.js"))

        // Reorder active tab left
        vm.moveTab("css/style.css", -1)
        assertEquals(
            listOf("css/style.css", "index.html", "js/app.js", "README.md", "about.html"),
            vm.uiState.value.tabs.map { it.relativePath }
        )

        // Wait until the LoadDocument command for the previous switch has been emitted
        val verBeforeBgClose = vm.uiState.value.loadVersion
        awaitCondition {
            emittedCommands.any { it is EditorCommand.LoadDocument && it.version == verBeforeBgClose }
        }
        emittedCommands.clear()

        // Closing a background tab does not reload or replace the active tab
        vm.closeTab("js/app.js")
        assertEquals("css/style.css", vm.uiState.value.activeTabPath)
        assertEquals(verBeforeBgClose, vm.uiState.value.loadVersion)
        assertTrue(emittedCommands.none { it is EditorCommand.LoadDocument })

        // Tapping the already-active tab does not reload document
        vm.openFile("css/style.css")
        assertEquals(verBeforeBgClose, vm.uiState.value.loadVersion)
        assertTrue(emittedCommands.none { it is EditorCommand.LoadDocument })

        // Closing the active tab switches to remaining tab and loads it
        vm.closeTab("css/style.css")
        assertEquals("about.html", vm.uiState.value.activeTabPath)
        assertEquals(verBeforeBgClose + 1, vm.uiState.value.loadVersion)
        assertTrue(
            "Expected LoadDocument for version ${verBeforeBgClose + 1}, got: $emittedCommands",
            emittedCommands.any { it is EditorCommand.LoadDocument && it.version == verBeforeBgClose + 1 }
        )

        collectJob.cancel()
    }

    @Test
    fun `multi-page demo auto-opens all HTML, CSS, JS, and JSON tabs on project launch`() = runTest {
        val project = repo.createProjectFromTemplate("Multi-Page Demo", ProjectTemplates.findById("multi_page"))
        val vm = IdeViewModel(project.id, repo)

        awaitCondition { vm.uiState.value.activeTabPath == "index.html" }
        assertEquals(
            listOf("index.html", "about.html", "contact.html", "css/theme.css", "js/nav.js", "data/site.json"),
            vm.uiState.value.tabs.map { it.relativePath }
        )
    }

    @Test
    fun `switching CM6 tabs flushes pending unsent edits before loading next tab`() = runTest {
        val project = repo.createProjectFromTemplate("Flush Tab Test", ProjectTemplates.findById("web_trio"))
        val vm = IdeViewModel(project.id, repo)
        awaitCondition { vm.uiState.value.activeTabPath == "index.html" }
        vm.onEngineChanged(EditorEngineType.CM6)

        val collectJob = backgroundScope.launch(testDispatcher) {
            vm.commands.collect { cmd ->
                if (cmd is EditorCommand.FlushContent) {
                    vm.onContentFlushed(cmd.requestId, "<h1>Flushed Before Switch</h1>")
                }
            }
        }

        vm.openFile("css/style.css")
        awaitCondition { vm.uiState.value.activeTabPath == "css/style.css" }
        val indexTab = vm.uiState.value.tabs.first { it.relativePath == "index.html" }
        assertEquals("<h1>Flushed Before Switch</h1>", indexTab.content)
        assertTrue(indexTab.isDirty)

        collectJob.cancel()
    }
}
