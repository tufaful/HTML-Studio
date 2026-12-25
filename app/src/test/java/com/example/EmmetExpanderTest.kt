package com.example

import com.example.data.repo.EmmetExpander
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmmetExpanderTest {

    @Test
    fun expandsHtmlBoilerplate() {
        val res = EmmetExpander.expand("!", "html")
        assertNotNull(res)
        assertTrue(res!!.expandedText.contains("<!DOCTYPE html>"))
        assertTrue(res.expandedText.contains("<meta name=\"viewport\""))
    }

    @Test
    fun expandsHtmlNestingClassesIdsAndMultiplication() {
        val res = EmmetExpander.expand("ul>li.item*3", "html")
        assertNotNull(res)
        val expected = """
            <ul>
              <li class="item"></li>
              <li class="item"></li>
              <li class="item"></li>
            </ul>
        """.trimIndent()
        assertEquals(expected, res!!.expandedText)
    }

    @Test
    fun expandsHtmlAttributesTextAndCounter() {
        val res = EmmetExpander.expand("a.btn[href=\"#\"]{Item \$}*2", "html")
        assertNotNull(res)
        val expected = """
            <a class="btn" href="#">Item 1</a>
            <a class="btn" href="#">Item 2</a>
        """.trimIndent()
        assertEquals(expected, res!!.expandedText)
    }

    @Test
    fun expandsSelfClosingTags() {
        val res = EmmetExpander.expand("img", "html")
        assertNotNull(res)
        assertEquals("""<img src="" alt="" />""", res!!.expandedText)
    }

    @Test
    fun expandsHtmlSiblingsAndId() {
        val res = EmmetExpander.expand("div#card>h2{Hi}+p{Body}", "html")
        assertNotNull(res)
        val expected = """
            <div id="card">
              <h2>Hi</h2>
              <p>Body</p>
            </div>
        """.trimIndent()
        assertEquals(expected, res!!.expandedText)
    }

    @Test
    fun expandsCssShorthandsAndUnits() {
        assertEquals("display: flex;", EmmetExpander.expand("df", "css")?.expandedText)
        assertEquals("justify-content: center;", EmmetExpander.expand("jcc", "css")?.expandedText)
        assertEquals("align-items: center;", EmmetExpander.expand("aic", "css")?.expandedText)
        assertEquals("padding: 16px;", EmmetExpander.expand("p16", "css")?.expandedText)
        assertEquals("margin: 0 auto;", EmmetExpander.expand("m0a", "css")?.expandedText)
        assertEquals("width: 100%;", EmmetExpander.expand("w100p", "css")?.expandedText)
        assertEquals("border-radius: 12px;", EmmetExpander.expand("br12", "css")?.expandedText)
        assertEquals("background-color: #0A84FF;", EmmetExpander.expand("bgc#0A84FF", "css")?.expandedText)
        assertEquals("opacity: 0.5;", EmmetExpander.expand("op0.5", "css")?.expandedText)
    }

    @Test
    fun extractsTokenBeforeCursorRespectingSpacesInBrackets() {
        val line = "  <section> nav.bar>a[title=\"Hello World\"]{Go}"
        val token = EmmetExpander.extractTokenBeforeCursor(line, line.length)
        assertEquals("nav.bar>a[title=\"Hello World\"]{Go}", token)
    }

    @Test
    fun rejectsUnknownCssOrBlankInput() {
        assertNull(EmmetExpander.expand("", "html"))
        assertNull(EmmetExpander.expand("   ", "css"))
        assertNull(EmmetExpander.expand("notacssprop", "css"))
    }

    @Test
    fun expandsHtmlClimbUpAndGrouping() {
        val climb = EmmetExpander.expand("div>p>span^div", "html")
        assertNotNull(climb)
        assertEquals(
            """
            <div>
              <p>
                <span></span>
              </p>
              <div></div>
            </div>
            """.trimIndent(),
            climb!!.expandedText
        )

        val grouped = EmmetExpander.expand("(header>h1)+(main>p*2)", "html")
        assertNotNull(grouped)
        assertEquals(
            """
            <header>
              <h1></h1>
            </header>
            <main>
              <p></p>
              <p></p>
            </main>
            """.trimIndent(),
            grouped!!.expandedText
        )
    }

    @Test
    fun expandsCssMultiValueBorderAndImportant() {
        assertEquals("padding: 8px 16px;", EmmetExpander.expand("p8 16", "css")?.expandedText)
        assertEquals("margin: 0 auto;", EmmetExpander.expand("m0 auto", "css")?.expandedText)
        assertEquals("border: 1px solid #ccc;", EmmetExpander.expand("b1px solid #ccc", "css")?.expandedText)
        assertEquals("display: flex !important;", EmmetExpander.expand("df!", "css")?.expandedText)
        assertEquals("padding: 16px !important;", EmmetExpander.expand("p16!", "css")?.expandedText)
    }
}
