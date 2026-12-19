package domain.strength

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DefaultPasswordPatternDetectorTest {

    private val detector = DefaultPasswordPatternDetector()

    @Test
    fun `empty password returns zero effective length and no warnings`() {
        val report = detector.inspect("")
        assertEquals(0, report.effectiveLength)
        assertTrue(report.warnings.isEmpty())
    }

    @Test
    fun `random strong password receives no penalty or warnings`() {
        val password = "K9#mP2\$vL8!qR5@z"
        val report = detector.inspect(password)
        assertEquals(password.length, report.effectiveLength)
        assertTrue(report.warnings.isEmpty(), "Avisos inesperados: ${report.warnings}")
    }

    @Test
    fun `repeated characters are heavily penalized`() {
        val report = detector.inspect("aaaaaaaaaaaa")
        assertEquals(1, report.effectiveLength)
        assertTrue(report.warnings.isNotEmpty())
    }

    @Test
    fun `numeric alphabetic and keyboard sequences are detected and penalized`() {
        val numericReport = detector.inspect("1234567890")
        assertTrue(numericReport.effectiveLength <= 2)
        assertTrue(numericReport.warnings.any { it.contains("sequência") })

        val reverseAlphaReport = detector.inspect("fedcba")
        assertEquals(1, reverseAlphaReport.effectiveLength)
        assertTrue(reverseAlphaReport.warnings.any { it.contains("sequência") })

        val qwertyReport = detector.inspect("qwertyuiop")
        assertEquals(1, qwertyReport.effectiveLength)
        assertTrue(qwertyReport.warnings.any { it.contains("sequência") })
    }

    @Test
    fun `common words are detected without double counting overlapping penalties`() {
        val commonReport = detector.inspect("Senha@2026")
        assertTrue(commonReport.effectiveLength < "Senha@2026".length)
        assertTrue(commonReport.warnings.any { it.contains("comum") })

        val overlapReport = detector.inspect("K9#mP2\$123456z")
        // '123456' tem 5 caracteres subsequentes penalizados uma única vez: 14 - 5 = 9
        assertEquals(9, overlapReport.effectiveLength)
    }

    @Test
    fun `low diversity alternating pattern is penalized`() {
        val report = detector.inspect("abababababab")
        assertEquals(2, report.effectiveLength)
        assertTrue(report.warnings.isNotEmpty())
    }
}
