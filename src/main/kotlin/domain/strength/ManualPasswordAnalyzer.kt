package domain.strength

import domain.generator.CharacterPoolProvider
import domain.model.CharacterCategory
import domain.model.PasswordAnalysisResult
import domain.model.PasswordStrengthEstimate
import domain.model.StrengthLevel
import java.math.BigInteger

class ManualPasswordAnalyzer(
    private val poolProvider: CharacterPoolProvider,
    private val patternDetector: PasswordPatternDetector,
    private val strengthEstimator: PasswordStrengthEstimator,
    private val crackTimeFormatter: CrackTimeFormatter,
) : PasswordAnalyzer {

    override fun analyze(password: String): PasswordAnalysisResult {
        if (password.isEmpty()) {
            return PasswordAnalysisResult(
                length = 0,
                effectivePoolSize = 0,
                strength = PasswordStrengthEstimate(
                    entropyBits = 0.0,
                    formattedCrackTime = crackTimeFormatter.formatSeconds(BigInteger.ZERO),
                    level = StrengthLevel.VERY_WEAK,
                ),
                detectedCategories = emptyList(),
                warnings = emptyList(),
            )
        }

        val accentsPool = poolProvider.getPool(CharacterCategory.ACCENTS)
        val specialsPool = poolProvider.getPool(CharacterCategory.SPECIALS)

        var hasLower = false
        var hasUpper = false
        var hasDigits = false
        var hasAccents = false
        var hasSpecials = false
        var hasUnicode = false

        for (ch in password) {
            when {
                ch in 'a'..'z' -> hasLower = true
                ch in 'A'..'Z' -> hasUpper = true
                ch in '0'..'9' -> hasDigits = true
                ch in accentsPool -> hasAccents = true
                ch in specialsPool -> hasSpecials = true
                else -> hasUnicode = true
            }
        }

        val detectedCategories = mutableListOf<String>()
        var effectivePoolSize = 0

        if (hasLower) {
            detectedCategories.add("Minúsculas")
            effectivePoolSize += ASCII_LOWER_SIZE
        }
        if (hasUpper) {
            detectedCategories.add("Maiúsculas")
            effectivePoolSize += ASCII_UPPER_SIZE
        }
        if (hasDigits) {
            detectedCategories.add("Números")
            effectivePoolSize += ASCII_DIGITS_SIZE
        }
        if (hasAccents) {
            detectedCategories.add("Acentos")
            effectivePoolSize += accentsPool.size
        }
        if (hasSpecials) {
            detectedCategories.add("Especiais")
            effectivePoolSize += specialsPool.size
        }
        if (hasUnicode) {
            detectedCategories.add("Unicode")
            effectivePoolSize += poolProvider.getPool(CharacterCategory.UNICODE).size
        }

        val patternReport = patternDetector.inspect(password)
        val estimate = strengthEstimator.estimate(patternReport.effectiveLength, effectivePoolSize)
        val warnings = patternReport.warnings.toMutableList()

        if (estimate.level < StrengthLevel.STRONG) {
            if (password.length < RECOMMENDED_MIN_LENGTH) {
                warnings.add("Considere usar pelo menos $RECOMMENDED_MIN_LENGTH caracteres")
            }
            if (detectedCategories.size == 1) {
                warnings.add("Combine letras, números e símbolos para aumentar a força")
            }
        }

        return PasswordAnalysisResult(
            length = password.length,
            effectivePoolSize = effectivePoolSize,
            strength = estimate,
            detectedCategories = detectedCategories,
            warnings = warnings,
        )
    }

    companion object {
        private const val ASCII_LOWER_SIZE: Int = 26
        private const val ASCII_UPPER_SIZE: Int = 26
        private const val ASCII_DIGITS_SIZE: Int = 10
        private const val RECOMMENDED_MIN_LENGTH: Int = 12
    }
}
