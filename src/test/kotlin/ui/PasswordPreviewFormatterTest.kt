package ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PasswordPreviewFormatterTest {

    private val formatter = PasswordPreviewFormatter(maxVisibleChars = 10, maxMaskedBullets = 5)

    @Test
    fun `masks short and long passwords safely`() {
        assertEquals("", formatter.format(null, isVisible = false))
        assertEquals("••••", formatter.format("abcd", isVisible = false))
        assertEquals("••••• (1.000 caracteres)", formatter.format("a".repeat(1_000), isVisible = false))
    }

    @Test
    fun `reveals short password completely and truncates very large password`() {
        assertEquals("secret123", formatter.format("secret123", isVisible = true))

        val huge = "x".repeat(1_000_000)
        val preview = formatter.format(huge, isVisible = true)
        assertEquals("xxxxxxxxxx... (+999.990 caracteres)", preview)
        assertTrue(preview.length < 60)
    }
}
