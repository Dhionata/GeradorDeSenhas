package ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class PasswordPreviewFormatter(
    private val maxVisibleChars: Int = DEFAULT_MAX_VISIBLE_CHARS,
    private val maxMaskedBullets: Int = DEFAULT_MAX_MASKED_BULLETS,
) {
    private val numberFormatSymbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR")).apply {
        groupingSeparator = '.'
    }

    fun format(password: String?, isVisible: Boolean): String {
        if (password.isNullOrEmpty()) return ""

        return if (isVisible) {
            if (password.length <= maxVisibleChars) {
                password
            } else {
                val remaining = password.length - maxVisibleChars
                "${password.take(maxVisibleChars)}... (+${formatNumber(remaining)} caracteres)"
            }
        } else {
            val bulletCount = minOf(password.length, maxMaskedBullets)
            val bullets = "•".repeat(bulletCount)
            if (password.length <= maxMaskedBullets) {
                bullets
            } else {
                "$bullets (${formatNumber(password.length)} caracteres)"
            }
        }
    }

    private fun formatNumber(value: Int): String = DecimalFormat("#,###", numberFormatSymbols).format(value)

    companion object {
        const val DEFAULT_MAX_VISIBLE_CHARS: Int = 128
        const val DEFAULT_MAX_MASKED_BULLETS: Int = 32
    }
}
