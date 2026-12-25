package com.example

import com.example.data.repo.CodeFormatter
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeFormatterTest {

    @Test
    fun `formats nested html with indentation`() {
        val raw = "<div><header><h1>Hi</h1></header><p>Body</p></div>"
        val out = CodeFormatter.format(raw, "html", tabSize = 2)
        assertTrue(out.contains("<div>\n  <header>\n    <h1>Hi</h1>\n  </header>"))
        assertTrue(out.contains("  <p>Body</p>\n</div>"))
    }

    @Test
    fun `formats css blocks with braces`() {
        val raw = ".card {\ncolor: red;\npadding: 8px;\n}"
        val out = CodeFormatter.format(raw, "css", tabSize = 2)
        assertTrue(out.contains(".card {\n  color: red;\n  padding: 8px;\n}"))
    }

    @Test
    fun `formats compact json`() {
        val raw = """{"name":"HTML Studio","offline":true}"""
        val out = CodeFormatter.format(raw, "json", tabSize = 2)
        assertTrue(out.contains("\"name\": \"HTML Studio\""))
        assertTrue(out.contains("\n  \"offline\": true\n}"))
    }

    @Test
    fun `preserves script template literals, pre whitespace, and html comments`() {
        val raw = """<div><!-- keep <b>raw</b> -->
<pre>  a   b
    c</pre>
<script>const html = `<b>Hi</b><span>!</span>`;</script></div>"""
        val out = CodeFormatter.format(raw, "html", tabSize = 2)
        assertTrue(out.contains("<!-- keep <b>raw</b> -->"))
        assertTrue(out.contains("<pre>  a   b\n    c</pre>"))
        assertTrue(out.contains("<script>const html = `<b>Hi</b><span>!</span>`;</script>"))
    }

    @Test
    fun `ignores braces inside js comments, regex literals, and css strings`() {
        val js = "function test() {\n// ignore { and '\n/* block } comment */\nconst re = /}/;\nreturn 1;\n}"
        val formattedJs = CodeFormatter.format(js, "js", tabSize = 2)
        assertTrue(formattedJs.contains("  // ignore { and '\n"))
        assertTrue(formattedJs.contains("  const re = /}/;\n"))
        assertTrue(formattedJs.contains("  return 1;\n}"))

        val css = ".icon::before {\ncontent: \"}\";\ncolor: red;\n}"
        val formattedCss = CodeFormatter.format(css, "css", tabSize = 2)
        assertTrue(formattedCss.contains("  content: \"}\";\n  color: red;\n}"))
    }

    @Test
    fun `keeps empty json compact and leaves invalid json unchanged`() {
        val empty = CodeFormatter.format("""{"a":{},"b":[]}""", "json", tabSize = 2)
        assertTrue(empty.contains("\"a\": {}"))
        assertTrue(empty.contains("\"b\": []"))

        val invalid = "{broken: true"
        assertTrue(CodeFormatter.format(invalid, "json", tabSize = 2) == invalid)
    }
}
