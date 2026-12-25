package com.example

import com.example.data.model.DiagnosticCategory
import com.example.data.model.DiagnosticSeverity
import com.example.data.model.ProjectTemplates
import com.example.data.repo.ProjectValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectValidatorTest {

    @Test
    fun `detects missing doctype, missing alt, and broken relative asset`() {
        val html = """
            <html>
              <head></head>
              <body>
                <img src="images/missing.png">
                <link rel="stylesheet" href="css/ok.css">
                <div><p>Oops</div>
              </body>
            </html>
        """.trimIndent()
        val diags = ProjectValidator.validateHtml(
            filePath = "index.html",
            content = html,
            existingPaths = setOf("index.html", "css/ok.css")
        )
        assertTrue(diags.any { it.message.contains("DOCTYPE", ignoreCase = true) })
        assertTrue(diags.any { it.category == DiagnosticCategory.ACCESSIBILITY && it.message.contains("alt") })
        assertTrue(diags.any { it.category == DiagnosticCategory.ASSETS && it.message.contains("images/missing.png") })
        assertFalse(diags.any { it.message.contains("css/ok.css") })
    }

    @Test
    fun `detects unmatched css brace`() {
        val diags = ProjectValidator.validateCss("style.css", ".box { color: white;")
        assertTrue(diags.any { it.severity == DiagnosticSeverity.ERROR && it.message.contains("closing brace") })
    }

    @Test
    fun `detects mismatched js delimiter and unterminated string`() {
        val diags1 = ProjectValidator.validateJs("app.js", "function f() { return [1, 2); }")
        assertTrue(diags1.any { it.severity == DiagnosticSeverity.ERROR })

        val diags2 = ProjectValidator.validateJs("app.js", "const s = \"hello;")
        assertTrue(diags2.any { it.message.contains("Unterminated string") })
    }

    @Test
    fun `validates well-formed json and rejects invalid json`() {
        assertTrue(ProjectValidator.validateJson("data.json", "{\"ok\": true}").isEmpty())
        assertTrue(ProjectValidator.validateJson("data.json", "{ok: broken}").isNotEmpty())
    }

    @Test
    fun `ignores commented out html and script strings and resolves directory index links`() {
        val html = """
            <!DOCTYPE html>
            <html lang="en">
              <head><title>Demo</title></head>
              <body>
                <!-- <img src="old.png"> <button></button> -->
                <a href="about/">About</a>
                <a href="contact">Contact</a>
                <script>
                  const tpl = '<img src="dynamic.png">';
                </script>
              </body>
            </html>
        """.trimIndent()
        val diags = ProjectValidator.validateHtml(
            filePath = "index.html",
            content = html,
            existingPaths = setOf("index.html", "about/index.html", "contact/index.html")
        )
        assertFalse(diags.any { it.message.contains("old.png") })
        assertFalse(diags.any { it.message.contains("dynamic.png") })
        assertFalse(diags.any { it.message.contains("about/") })
        assertFalse(diags.any { it.message.contains("contact") })
        assertFalse(diags.any { it.category == DiagnosticCategory.ACCESSIBILITY })
    }

    @Test
    fun `handles css strings and js regex literals without false positives`() {
        val cssDiags = ProjectValidator.validateCss("style.css", """.quote::after { content: "}"; }""")
        assertTrue(cssDiags.none { it.severity == DiagnosticSeverity.ERROR })

        val jsDiags = ProjectValidator.validateJs("app.js", """const re1 = /foo'bar/; const re2 = /[}]/;""")
        assertTrue(jsDiags.none { it.severity == DiagnosticSeverity.ERROR })
    }

    @Test
    fun `reports malformed js declarations`() {
        val diags1 = ProjectValidator.validateJs("app.js", "const = 123;")
        assertTrue(diags1.any { it.severity == DiagnosticSeverity.ERROR })

        val diags2 = ProjectValidator.validateJs("app.js", "let x =;")
        assertTrue(diags2.any { it.severity == DiagnosticSeverity.ERROR })
    }

    @Test
    fun `all built-in templates including multi-file demos validate with zero errors or warnings`() {
        assertTrue(ProjectTemplates.all.any { it.id == "multi_page" && it.files.size >= 5 })
        assertTrue(ProjectTemplates.all.any { it.id == "notes_multi" && it.files.size >= 5 })
        assertTrue(ProjectTemplates.all.any { it.id == "docs_portal" && it.files.size >= 5 })

        ProjectTemplates.all.forEach { tpl ->
            val diags = ProjectValidator.validateProject(tpl.files, tpl.files.keys)
            val problems = diags.filter {
                it.severity == DiagnosticSeverity.ERROR || it.severity == DiagnosticSeverity.WARNING
            }
            assertTrue("Template ${tpl.id} had diagnostics: $problems", problems.isEmpty())
        }
    }
}
