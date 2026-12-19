package domain.strength

import domain.generator.DefaultCharacterPoolProvider
import domain.model.PasswordType
import domain.model.StrengthLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.ln
import kotlin.system.measureTimeMillis

class BruteForceStrengthEstimatorTest {

    private val poolProvider = DefaultCharacterPoolProvider()
    private val formatter = PortugueseCrackTimeFormatter()
    private val estimator = BruteForceStrengthEstimator(poolProvider, formatter)

    @Test
    fun `empty password has zero entropy and very weak strength`() {
        val estimate = estimator.estimate("", PasswordType.LETTERS_NUMBERS)
        assertEquals(0.0, estimate.entropyBits)
        assertEquals("Instantâneo", estimate.formattedCrackTime)
        assertEquals(StrengthLevel.VERY_WEAK, estimate.level)
    }

    @Test
    fun `calculates entropy bits accurately`() {
        val estimate = estimator.estimate(12, PasswordType.LETTERS_NUMBERS)
        val expectedEntropy = 12.0 * (ln(62.0) / ln(2.0))
        assertEquals(expectedEntropy, estimate.entropyBits, 1e-6)
    }

    @Test
    fun `classifies strength levels consistently from very weak to very strong`() {
        assertEquals(StrengthLevel.VERY_WEAK, estimator.estimate(6, PasswordType.NUMBERS).level)
        assertEquals(StrengthLevel.WEAK, estimator.estimate(8, PasswordType.LETTERS_NUMBERS).level)
        assertEquals(StrengthLevel.FAIR, estimator.estimate(10, PasswordType.LETTERS).level)
        assertEquals(StrengthLevel.STRONG, estimator.estimate(11, PasswordType.LETTERS_NUMBERS).level)
        assertEquals(StrengthLevel.VERY_STRONG, estimator.estimate(16, PasswordType.LETTERS_NUMBERS_SPECIALS).level)
    }

    @Test
    fun `one million character all-mixed estimate finishes almost instantaneously in O(1)`() {
        // Garante que o pool Unicode já esteja inicializado antes de medir o estimador.
        poolProvider.getPoolSize(PasswordType.ALL_MIXED)

        lateinit var estimate: domain.model.PasswordStrengthEstimate
        val elapsedMillis = measureTimeMillis {
            estimate = estimator.estimate(1_000_000, PasswordType.ALL_MIXED)
        }

        assertTrue(elapsedMillis < 50L, "Estimativa O(1) demorou ${elapsedMillis}ms (esperado < 50ms)")
        assertEquals(StrengthLevel.VERY_STRONG, estimate.level)
        assertTrue(estimate.formattedCrackTime.contains("e+"))
        assertTrue(estimate.formattedCrackTime.endsWith(" anos"))
        assertTrue(estimate.entropyBits > 10_000_000.0)
    }
}
