package domain.strength

interface PasswordPatternDetector {
    fun inspect(password: String): PasswordPatternReport
}
