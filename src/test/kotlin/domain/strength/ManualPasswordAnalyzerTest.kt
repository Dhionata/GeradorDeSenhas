package domain.strength

import domain.generator.DefaultCharacterPoolProvider
import domain.model.StrengthLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ManualPasswordAnalyzerTest {

    private val poolProvider = DefaultCharacterPoolProvider()
    private val formatter = PortugueseCrackTimeFormatter()
    private val estimator = BruteForceStrengthEstimator(poolProvider, formatter)
    private val detector = DefaultPasswordPatternDetector()
    private val analyzer = ManualPasswordAnalyzer(poolProvider, detector, estimator, formatter)

    @Test
    fun `empty password returns empty very weak analysis`() {
        val result = analyzer.analyze("")
        assertEquals(0, result.length)
        assertEquals(0, result.effectivePoolSize)
        assertEquals(StrengthLevel.VERY_WEAK, result.strength.level)
        assertEquals("Instantâneo", result.strength.formattedCrackTime)
        assertTrue(result.detectedCategories.isEmpty())
    }

    @Test
    fun `detects lowercase and uppercase separately for effective pool size`() {
        val lowerOnly = analyzer.analyze("xkqmwzpt")
        val mixedCase = analyzer.analyze("XkQmWzPt")

        assertEquals(26, lowerOnly.effectivePoolSize)
        assertEquals(listOf("Minúsculas"), lowerOnly.detectedCategories)

        assertEquals(52, mixedCase.effectivePoolSize)
        assertEquals(listOf("Minúsculas", "Maiúsculas"), mixedCase.detectedCategories)
        assertTrue(mixedCase.strength.entropyBits > lowerOnly.strength.entropyBits)
    }

    @Test
    fun `detects accents specials and unicode categories accurately`() {
        val result = analyzer.analyze("Áb9!λ")
        assertTrue("Minúsculas" in result.detectedCategories)
        assertTrue("Números" in result.detectedCategories)
        assertTrue("Acentos" in result.detectedCategories)
        assertTrue("Especiais" in result.detectedCategories)
        assertTrue("Unicode" in result.detectedCategories)
    }

    @Test
    fun `weak human patterns like 123456789012 and aaaaaaaaaaaa are classified as very weak`() {
        val sequential = analyzer.analyze("123456789012")
        assertEquals(StrengthLevel.VERY_WEAK, sequential.strength.level)
        assertTrue(sequential.warnings.isNotEmpty())

        val repeated = analyzer.analyze("aaaaaaaaaaaa")
        assertEquals(StrengthLevel.VERY_WEAK, repeated.strength.level)
        assertTrue(repeated.warnings.isNotEmpty())
    }

    @Test
    fun `complex manual password is classified as very strong with no warnings`() {
        val strong = analyzer.analyze("K9#mP2\$vL8!qR5@z")
        assertEquals(StrengthLevel.VERY_STRONG, strong.strength.level)
        assertTrue(strong.warnings.isEmpty(), "Avisos inesperados: ${strong.warnings}")
        assertEquals(listOf("Minúsculas", "Maiúsculas", "Números", "Especiais"), strong.detectedCategories)
    }
}
