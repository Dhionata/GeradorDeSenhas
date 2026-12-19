package ui.theme

import domain.model.StrengthLevel
import java.awt.Color
import java.awt.Font

object UiPalette {
    val background = Color(24, 26, 31)
    val surface = Color(33, 36, 43)
    val textPrimary = Color(241, 245, 249)
    val textSecondary = Color(148, 163, 184)
    val textMuted = Color(100, 116, 139)

    val success = Color(46, 204, 113)
    val warning = Color(243, 156, 18)
    val error = Color(231, 76, 60)
    val info = Color(52, 152, 219)

    val strengthVeryWeak = Color(231, 76, 60)
    val strengthWeak = Color(230, 126, 34)
    val strengthFair = Color(241, 196, 15)
    val strengthStrong = Color(46, 204, 113)
    val strengthVeryStrong = Color(26, 188, 156)

    val titleFont = Font("Segoe UI", Font.BOLD, 24)
    val subtitleFont = Font("Segoe UI", Font.PLAIN, 12)
    val labelFont = Font("Segoe UI", Font.BOLD, 13)
    val inputFont = Font("Segoe UI", Font.PLAIN, 15)
    val previewFont = Font("Consolas", Font.PLAIN, 14)
    val buttonFont = Font("Segoe UI", Font.BOLD, 13)
    val strengthFont = Font("Segoe UI", Font.BOLD, 12)
    val detailsFont = Font("Segoe UI", Font.PLAIN, 12)
    val statusFont = Font("Segoe UI", Font.PLAIN, 13)
    val versionFont = Font("Segoe UI", Font.PLAIN, 11)

    fun colorFor(level: StrengthLevel): Color = when (level) {
        StrengthLevel.VERY_WEAK -> strengthVeryWeak
        StrengthLevel.WEAK -> strengthWeak
        StrengthLevel.FAIR -> strengthFair
        StrengthLevel.STRONG -> strengthStrong
        StrengthLevel.VERY_STRONG -> strengthVeryStrong
    }
}
