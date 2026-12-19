package domain.model

data class PasswordStrengthEstimate(
    val entropyBits: Double,
    val formattedCrackTime: String,
    val level: StrengthLevel,
)
