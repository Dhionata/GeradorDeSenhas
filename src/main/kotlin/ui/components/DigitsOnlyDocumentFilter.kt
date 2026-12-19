package ui.components

import javax.swing.text.AttributeSet
import javax.swing.text.DocumentFilter

class DigitsOnlyDocumentFilter(
    private val maxDigits: Int = DEFAULT_MAX_DIGITS,
) : DocumentFilter() {

    init {
        require(maxDigits >= 1) { "maxDigits deve ser >= 1." }
    }

    override fun insertString(fb: FilterBypass, offset: Int, string: String?, attr: AttributeSet?) {
        if (string.isNullOrEmpty()) return
        val resultingLength = fb.document.length + string.length
        if (resultingLength <= maxDigits && string.all { it in '0'..'9' }) {
            super.insertString(fb, offset, string, attr)
        }
    }

    override fun replace(fb: FilterBypass, offset: Int, length: Int, text: String?, attrs: AttributeSet?) {
        if (text == null) {
            super.replace(fb, offset, length, null, attrs)
            return
        }
        val resultingLength = fb.document.length - length + text.length
        if (resultingLength <= maxDigits && text.all { it in '0'..'9' }) {
            super.replace(fb, offset, length, text, attrs)
        }
    }

    companion object {
        const val DEFAULT_MAX_DIGITS: Int = 7
    }
}
