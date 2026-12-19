package domain.generator

import domain.model.CharacterCategory
import domain.model.PasswordType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class DefaultCharacterPoolProviderTest {

    private val provider = DefaultCharacterPoolProvider()

    @ParameterizedTest
    @EnumSource(CharacterCategory::class)
    fun `every character category pool is non-empty and deduplicated`(category: CharacterCategory) {
        val pool = provider.getPool(category)
        assertTrue(pool.size > 0, "Pool de $category não deve ser vazio")

        val chars = pool.toCharArray()
        assertEquals(chars.size, chars.toSet().size, "Pool de $category não deve conter caracteres duplicados")
    }

    @ParameterizedTest
    @EnumSource(PasswordType::class)
    fun `every password type pool is cached and deduplicated`(type: PasswordType) {
        val first = provider.getPool(type)
        val second = provider.getPool(type)

        assertSame(first, second, "Pool de $type deve ser cacheado")
        assertEquals(first.size, provider.getPoolSize(type))

        val chars = first.toCharArray()
        assertEquals(chars.size, chars.toSet().size, "Pool de $type não deve conter duplicatas")
    }

    @Test
    fun `unicode pool excludes base categories and invalid UTF-8 or control characters`() {
        val letters = provider.getPool(CharacterCategory.LETTERS)
        val numbers = provider.getPool(CharacterCategory.NUMBERS)
        val accents = provider.getPool(CharacterCategory.ACCENTS)
        val specials = provider.getPool(CharacterCategory.SPECIALS)
        val unicode = provider.getPool(CharacterCategory.UNICODE)

        for (i in 0 until unicode.size) {
            val ch = unicode[i]
            assertFalse(ch in letters)
            assertFalse(ch in numbers)
            assertFalse(ch in accents)
            assertFalse(ch in specials)
            assertFalse(ch.isSurrogate())
            assertFalse(ch.isISOControl())
            assertFalse(ch.isWhitespace())
            assertTrue(ch.isDefined())
            assertFalse(ch.isIdentifierIgnorable())

            val original = ch.toString()
            val roundTrip = original.toByteArray(Charsets.UTF_8).toString(Charsets.UTF_8)
            assertEquals(original, roundTrip, "Caractere U+${ch.code.toString(16)} falhou no round-trip UTF-8")
        }
    }

    @Test
    fun `toCharArray returns defensive copy protecting cached pool`() {
        val pool = provider.getPool(PasswordType.NUMBERS)
        val originalFirstChar = pool[0]
        val copy = pool.toCharArray()
        copy[0] = if (originalFirstChar == '0') '9' else '0'

        assertEquals(originalFirstChar, pool[0])
        assertNotEquals(copy[0], pool[0])
    }
}
