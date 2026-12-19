package ui.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import javax.swing.text.PlainDocument

class DigitsOnlyDocumentFilterTest {

    @Test
    fun `accepts only ascii digits up to maxDigits`() {
        val document = PlainDocument().apply {
            documentFilter = DigitsOnlyDocumentFilter(maxDigits = 4)
        }

        document.insertString(0, "12", null)
        assertEquals("12", document.getText(0, document.length))

        document.insertString(2, "ab", null)
        assertEquals("12", document.getText(0, document.length))

        document.insertString(2, "٣", null)
        assertEquals("12", document.getText(0, document.length))

        document.insertString(2, "345", null)
        assertEquals("12", document.getText(0, document.length))

        document.insertString(2, "34", null)
        assertEquals("1234", document.getText(0, document.length))
    }

    @Test
    fun `null text in replace or insert does not throw NullPointerException`() {
        val document = PlainDocument().apply {
            documentFilter = DigitsOnlyDocumentFilter(maxDigits = 7)
        }

        document.insertString(0, "123", null)
        document.insertString(0, null, null)
        assertEquals("123", document.getText(0, document.length))

        document.replace(0, document.length, null, null)
        assertEquals("", document.getText(0, document.length))
    }
}
