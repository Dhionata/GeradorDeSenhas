package domain.strength

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigInteger

class PortugueseCrackTimeFormatterTest {

    private val formatter = PortugueseCrackTimeFormatter()

    @Test
    fun `formats instant and singular or plural units properly`() {
        assertEquals("Instantâneo", formatter.formatSeconds(BigInteger.ZERO))
        assertEquals("1 segundo", formatter.formatSeconds(BigInteger.ONE))
        assertEquals("59 segundos", formatter.formatSeconds(BigInteger.valueOf(59)))
        assertEquals("1 minuto", formatter.formatSeconds(BigInteger.valueOf(60)))
        assertEquals("2 minutos", formatter.formatSeconds(BigInteger.valueOf(125)))
        assertEquals("1 hora", formatter.formatSeconds(BigInteger.valueOf(3_600)))
        assertEquals("23 horas", formatter.formatSeconds(BigInteger.valueOf(86_399)))
        assertEquals("1 dia", formatter.formatSeconds(BigInteger.valueOf(86_400)))
        assertEquals("364 dias", formatter.formatSeconds(BigInteger.valueOf(364L * 86_400L)))
        assertEquals("1 ano", formatter.formatSeconds(BigInteger.valueOf(365L * 86_400L)))
        assertEquals("1.500 anos", formatter.formatSeconds(BigInteger.valueOf(1_500L * 365L * 86_400L)))
    }

    @Test
    fun `formats billions of years in scientific notation with proper rounding`() {
        val yearSeconds = BigInteger.valueOf(31_536_000L)
        val oneBillionYears = BigInteger.valueOf(1_000_000_000L).multiply(yearSeconds)
        assertEquals("1.000e+9 anos", formatter.formatSeconds(oneBillionYears))

        val roundingCarryYears = BigInteger.valueOf(9_999_900_000L).multiply(yearSeconds)
        assertEquals("1.000e+10 anos", formatter.formatSeconds(roundingCarryYears))
    }

    @Test
    fun `formats extreme logarithmic exponents without overflow`() {
        val formatted = formatter.formatScientificYears(4_740_000.30103)
        assertTrue(formatted.startsWith("2.000e+4740000"), "Valor inesperado: $formatted")
        assertTrue(formatted.endsWith(" anos"))
    }
}
