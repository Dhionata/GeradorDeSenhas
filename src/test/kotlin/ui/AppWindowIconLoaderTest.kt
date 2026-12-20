package ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AppWindowIconLoaderTest {
    @Test
    fun `loads all bundled multi-resolution PNG app icons`() {
        val icons = AppWindowIconLoader.loadIcons()
        assertEquals(5, icons.size)
        assertTrue(icons.all { it.getWidth(null) > 0 && it.getHeight(null) > 0 })
    }

    @Test
    fun `bundles Windows ICO and SVG icon assets in resources`() {
        assertNotNull(AppWindowIconLoader::class.java.getResourceAsStream("/icons/app.ico"))
        assertNotNull(AppWindowIconLoader::class.java.getResourceAsStream("/icons/app.svg"))
    }
}
