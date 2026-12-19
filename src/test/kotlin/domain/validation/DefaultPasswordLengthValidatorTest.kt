package domain.validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DefaultPasswordLengthValidatorTest {

    private val validator = DefaultPasswordLengthValidator()

    @Test
    fun `blank input returns empty invalid result`() {
        val result = validator.validate("   ")
        val invalid = assertInstanceOf(InvalidPasswordLength::class.java, result)
        assertTrue(invalid.isEmptyInput)
    }

    @Test
    fun `non-numeric and non-ascii digits are rejected`() {
        val alphaResult = assertInstanceOf(InvalidPasswordLength::class.java, validator.validate("12a"))
        assertFalse(alphaResult.isEmptyInput)
        assertEquals("Insira um número válido.", alphaResult.reason)

        val arabicDigitResult = assertInstanceOf(InvalidPasswordLength::class.java, validator.validate("١٢"))
        assertFalse(arabicDigitResult.isEmptyInput)
        assertEquals("Insira um número válido.", arabicDigitResult.reason)
    }

    @Test
    fun `boundary values are validated accurately`() {
        assertInstanceOf(InvalidPasswordLength::class.java, validator.validate("0"))

        val minValid = assertInstanceOf(ValidPasswordLength::class.java, validator.validate("1"))
        assertEquals(1, minValid.length)

        val maxValid = assertInstanceOf(ValidPasswordLength::class.java, validator.validate("1000000"))
        assertEquals(1_000_000, maxValid.length)

        val aboveMax = assertInstanceOf(InvalidPasswordLength::class.java, validator.validate("1000001"))
        assertTrue(aboveMax.reason.contains("1.000.000"))
    }

    @Test
    fun `integer overflow reports max length error instead of generic parse error`() {
        val overflow = assertInstanceOf(InvalidPasswordLength::class.java, validator.validate("99999999999999"))
        assertFalse(overflow.isEmptyInput)
        assertTrue(overflow.reason.contains("1.000.000"))
    }
}
