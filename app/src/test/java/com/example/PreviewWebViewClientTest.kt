package com.example

import com.example.data.security.PreviewWebViewClient
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewWebViewClientTest {

    private fun newClient() = PreviewWebViewClient(
        projectRootProvider = { null },
        allowExternalCdnProvider = { false },
        unsavedOverridesProvider = { emptyMap() },
        onExternalBlocked = {},
        onExternalCdnNotice = {},
        onPageLoaded = {}
    )

    @Test
    fun injectShimSkipsCommentedOutHeadTag() {
        val html = """
            <!DOCTYPE html>
            <!-- <head><title>fake</title></head> -->
            <html>
            <head>
              <title>Real</title>
            </head>
            <body>Hello</body>
            </html>
        """.trimIndent()

        val injected = newClient().injectShim(html)
        val realHeadIdx = injected.indexOf("<head>\n  <title>Real</title>")
        val shimIdx = injected.indexOf("data-htmlstudio-shim=\"1\"")
        assertTrue("Expected shim to be injected", shimIdx >= 0)
        assertTrue(
            "Expected shim after real <head>, not inside HTML comment (shim=$shimIdx, realHead=$realHeadIdx)",
            shimIdx > realHeadIdx
        )
    }
}
