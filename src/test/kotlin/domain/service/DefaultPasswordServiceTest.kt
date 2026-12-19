package domain.service

import domain.generator.DefaultCharacterPoolProvider
import domain.generator.SecurePasswordGenerator
import domain.model.PasswordType
import domain.model.StrengthLevel
import domain.strength.BruteForceStrengthEstimator
import domain.strength.DefaultPasswordPatternDetector
import domain.strength.ManualPasswordAnalyzer
import domain.strength.PortugueseCrackTimeFormatter
import domain.validation.DefaultPasswordLengthValidator
import domain.validation.InvalidPasswordLengthException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import support.DeterministicRandomSource
import support.FakeClipboardService

class DefaultPasswordServiceTest {

    private val poolProvider = DefaultCharacterPoolProvider()
    private val validator = DefaultPasswordLengthValidator()
    private val formatter = PortugueseCrackTimeFormatter()
    private val estimator = BruteForceStrengthEstimator(poolProvider, formatter)
    private val analyzer = ManualPasswordAnalyzer(
        poolProvider = poolProvider,
        patternDetector = DefaultPasswordPatternDetector(),
        strengthEstimator = estimator,
        crackTimeFormatter = formatter,
    )

    @Test
    fun `generates password, estimates strength and copies to clipboard`() {
        val clipboard = FakeClipboardService()
        val generator = SecurePasswordGenerator(poolProvider, DeterministicRandomSource(intArrayOf(0, 1, 2, 3, 4, 5)))
        val service = DefaultPasswordService(validator, generator, estimator, analyzer, clipboard)

        val result = service.generate("6", PasswordType.NUMBERS, copyToClipboard = true)

        assertTrue(result.isSuccess)
        val generated = result.getOrThrow()
        assertEquals("012345", generated.password)
        assertEquals("012345", clipboard.lastCopiedText)
        assertEquals(1, clipboard.copyCallCount)
        assertTrue(generated.copiedToClipboard)
        assertNull(generated.clipboardError)
    }

    @Test
    fun `keeps generated password when clipboard fails`() {
        val clipboard = FakeClipboardService(failure = IllegalStateException("Clipboard ocupado"))
        val generator = SecurePasswordGenerator(poolProvider, DeterministicRandomSource(intArrayOf(1, 2, 3, 4)))
        val service = DefaultPasswordService(validator, generator, estimator, analyzer, clipboard)

        val result = service.generate("4", PasswordType.NUMBERS, copyToClipboard = true)

        assertTrue(result.isSuccess)
        val generated = result.getOrThrow()
        assertEquals("1234", generated.password)
        assertFalse(generated.copiedToClipboard)
        assertEquals("Clipboard ocupado", generated.clipboardError)
    }

    @Test
    fun `does not touch clipboard when copyToClipboard is false`() {
        val clipboard = FakeClipboardService()
        val generator = SecurePasswordGenerator(poolProvider, DeterministicRandomSource(intArrayOf(7, 8)))
        val service = DefaultPasswordService(validator, generator, estimator, analyzer, clipboard)

        val result = service.generate("2", PasswordType.NUMBERS, copyToClipboard = false)

        assertTrue(result.isSuccess)
        val generated = result.getOrThrow()
        assertFalse(generated.copiedToClipboard)
        assertEquals(0, clipboard.copyCallCount)
    }

    @Test
    fun `returns InvalidPasswordLengthException for empty and invalid inputs`() {
        val clipboard = FakeClipboardService()
        val generator = SecurePasswordGenerator(poolProvider, DeterministicRandomSource(intArrayOf(0)))
        val service = DefaultPasswordService(validator, generator, estimator, analyzer, clipboard)

        val emptyFailure = service.generate("", PasswordType.LETTERS).exceptionOrNull()
        val emptyException = assertInstanceOf(InvalidPasswordLengthException::class.java, emptyFailure)
        assertTrue(emptyException.isEmptyInput)

        val zeroFailure = service.generate("0", PasswordType.LETTERS).exceptionOrNull()
        val zeroException = assertInstanceOf(InvalidPasswordLengthException::class.java, zeroFailure)
        assertFalse(zeroException.isEmptyInput)
        assertEquals(0, clipboard.copyCallCount)
    }

    @Test
    fun `analyzes typed passwords without modifying clipboard`() {
        val clipboard = FakeClipboardService()
        val generator = SecurePasswordGenerator(poolProvider, DeterministicRandomSource(intArrayOf(0)))
        val service = DefaultPasswordService(validator, generator, estimator, analyzer, clipboard)

        val weak = service.analyze("123456")
        assertEquals(StrengthLevel.VERY_WEAK, weak.strength.level)
        assertTrue(weak.warnings.isNotEmpty())

        val strong = service.analyze("K9#mP2\$vL8!qR5@z")
        assertEquals(StrengthLevel.VERY_STRONG, strong.strength.level)
        assertEquals(0, clipboard.copyCallCount)
    }
}
