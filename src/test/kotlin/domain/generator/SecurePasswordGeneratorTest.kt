package domain.generator

import domain.model.PasswordType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.RepeatedTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import support.DeterministicRandomSource
import java.util.concurrent.Callable
import java.util.concurrent.Executors

class SecurePasswordGeneratorTest {

    private val poolProvider = DefaultCharacterPoolProvider()
    private val generator = SecurePasswordGenerator(poolProvider, SecureRandomSource())

    @ParameterizedTest
    @EnumSource(PasswordType::class)
    fun `generated password matches length and belongs strictly to pool`(type: PasswordType) {
        val length = 20_000
        val pool = poolProvider.getPool(type)
        val password = generator.generate(length, type)

        assertEquals(length, password.length)
        for (ch in password) {
            assertTrue(ch in pool, "Caractere '$ch' fora do pool de $type")
        }
    }

    @Test
    fun `non-positive lengths return empty string`() {
        assertEquals("", generator.generate(0, PasswordType.LETTERS))
        assertEquals("", generator.generate(-5, PasswordType.ALL_MIXED))
    }

    @Test
    fun `deterministic random source produces repeatable output`() {
        val deterministicGenerator = SecurePasswordGenerator(
            poolProvider = poolProvider,
            randomSource = DeterministicRandomSource(intArrayOf(0, 1, 2, 3, 4)),
        )

        val first = deterministicGenerator.generate(5, PasswordType.NUMBERS)
        assertEquals("01234", first)
    }

    @RepeatedTest(3)
    fun `all mixed distribution covers wide range uniformly`() {
        val sampleSize = 200_000
        val password = generator.generate(sampleSize, PasswordType.ALL_MIXED)
        val poolSize = poolProvider.getPoolSize(PasswordType.ALL_MIXED)
        val counts = password.groupingBy { it }.eachCount()

        val average = counts.values.average()
        val expectedAverage = sampleSize.toDouble() / poolSize
        val uniqueRatio = counts.size.toDouble() / poolSize

        assertTrue(average <= expectedAverage + 1.5, "Média observada ($average) muito acima da esperada ($expectedAverage)")
        assertTrue(uniqueRatio > 0.90, "Diversidade de caracteres únicos muito baixa: $uniqueRatio")
    }

    @Test
    fun `concurrent generation across threads is thread-safe`() {
        val executor = Executors.newFixedThreadPool(4)
        try {
            val tasks = List(16) {
                Callable {
                    val password = generator.generate(5_000, PasswordType.LETTERS_NUMBERS_SPECIALS)
                    assertEquals(5_000, password.length)
                    password
                }
            }
            val results = executor.invokeAll(tasks).map { it.get() }
            assertEquals(results.size, results.toSet().size)
        } finally {
            executor.shutdownNow()
        }
    }
}
