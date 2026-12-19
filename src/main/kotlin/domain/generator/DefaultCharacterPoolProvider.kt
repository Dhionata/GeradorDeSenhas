package domain.generator

import domain.model.CharacterCategory
import domain.model.CharacterPool
import domain.model.PasswordType
import java.util.concurrent.ConcurrentHashMap

class DefaultCharacterPoolProvider : CharacterPoolProvider {
    private val lettersPool: CharacterPool = CharacterPool(
        deduplicate(('a'..'z').toList().toCharArray() + ('A'..'Z').toList().toCharArray()),
    )
    private val numbersPool: CharacterPool = CharacterPool(
        deduplicate(('0'..'9').toList().toCharArray()),
    )
    private val accentsPool: CharacterPool = CharacterPool(
        deduplicate(ACCENTS_CHARS.toCharArray()),
    )
    private val specialsPool: CharacterPool = CharacterPool(
        deduplicate(SPECIALS_CHARS.toCharArray()),
    )

    private val unicodePool: CharacterPool by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildUnicodePool()
    }

    private val typeCache: ConcurrentHashMap<PasswordType, CharacterPool> = ConcurrentHashMap()

    override fun getPool(category: CharacterCategory): CharacterPool = when (category) {
        CharacterCategory.LETTERS -> lettersPool
        CharacterCategory.NUMBERS -> numbersPool
        CharacterCategory.ACCENTS -> accentsPool
        CharacterCategory.SPECIALS -> specialsPool
        CharacterCategory.UNICODE -> unicodePool
    }

    override fun getPool(type: PasswordType): CharacterPool {
        return typeCache.computeIfAbsent(type) { requestedType ->
            if (requestedType.categories.size == 1) {
                getPool(requestedType.categories.first())
            } else {
                combinePools(requestedType.categories)
            }
        }
    }

    override fun getPoolSize(type: PasswordType): Int = getPool(type).size

    private fun combinePools(categories: Set<CharacterCategory>): CharacterPool {
        val pools = categories.map(::getPool)
        val totalCapacity = pools.sumOf { it.size }
        val seen = BooleanArray(CHAR_SPACE_SIZE)
        val result = CharArray(totalCapacity)
        var index = 0

        for (pool in pools) {
            for (i in 0 until pool.size) {
                val ch = pool[i]
                val code = ch.code
                if (!seen[code]) {
                    seen[code] = true
                    result[index++] = ch
                }
            }
        }

        return CharacterPool(if (index == result.size) result else result.copyOf(index))
    }

    private fun buildUnicodePool(): CharacterPool {
        val excluded = BooleanArray(CHAR_SPACE_SIZE)
        markExcluded(excluded, lettersPool)
        markExcluded(excluded, numbersPool)
        markExcluded(excluded, accentsPool)
        markExcluded(excluded, specialsPool)

        val buffer = CharArray(CHAR_SPACE_SIZE)
        var count = 0

        for (code in 0 until CHAR_SPACE_SIZE) {
            if (excluded[code]) continue
            val ch = code.toChar()
            if (isValidExtraUnicodeChar(ch)) {
                buffer[count++] = ch
            }
        }

        return CharacterPool(buffer.copyOf(count))
    }

    private fun markExcluded(excluded: BooleanArray, pool: CharacterPool) {
        for (i in 0 until pool.size) {
            excluded[pool[i].code] = true
        }
    }

    private fun isValidExtraUnicodeChar(char: Char): Boolean {
        return !char.isSurrogate() &&
            !char.isISOControl() &&
            !char.isWhitespace() &&
            char.isDefined() &&
            !char.isIdentifierIgnorable()
    }

    private fun deduplicate(chars: CharArray): CharArray {
        val seen = BooleanArray(CHAR_SPACE_SIZE)
        val result = CharArray(chars.size)
        var index = 0
        for (ch in chars) {
            val code = ch.code
            if (!seen[code]) {
                seen[code] = true
                result[index++] = ch
            }
        }
        return if (index == result.size) result else result.copyOf(index)
    }

    companion object {
        private const val CHAR_SPACE_SIZE: Int = Char.MAX_VALUE.code + 1
        private const val ACCENTS_CHARS: String = "àáâãäèéêëìíîïòóôõöùúûüýÿÁÀÂÃÄÉÈÊËÍÌÎÏÓÒÔÖÕÚÙÛÜÝ"
        private const val SPECIALS_CHARS: String = "!@²#%¨\"&*()-_+/.\$£³¢¬?<> ,;:°çÇ~^{}ª[]º'|§´`\\"
    }
}
