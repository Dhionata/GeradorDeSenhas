package domain.model

enum class StrengthLevel(
    val label: String,
    val progressPercent: Int,
) {
    VERY_WEAK("Muito fraca", 15),
    WEAK("Fraca", 35),
    FAIR("Moderada", 60),
    STRONG("Forte", 82),
    VERY_STRONG("Muito forte", 100),
}
