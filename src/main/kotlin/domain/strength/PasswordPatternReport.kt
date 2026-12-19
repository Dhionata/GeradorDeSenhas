package domain.strength

data class PasswordPatternReport(
    val effectiveLength: Int,
    val warnings: List<String>,
)
