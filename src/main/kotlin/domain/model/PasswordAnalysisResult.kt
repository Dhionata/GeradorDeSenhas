package domain.model

data class PasswordAnalysisResult(
    val length: Int,
    val effectivePoolSize: Int,
    val strength: PasswordStrengthEstimate,
    val detectedCategories: List<String>,
    val warnings: List<String>,
)
