package domain.model

import java.util.BitSet

class CharacterPool(
    private val chars: CharArray,
) {
    val size: Int
        get() = chars.size

    private val lookup: BitSet by lazy(LazyThreadSafetyMode.PUBLICATION) {
        BitSet(Char.MAX_VALUE.code + 1).apply {
            for (ch in chars) {
                set(ch.code)
            }
        }
    }

    fun isEmpty(): Boolean = chars.isEmpty()

    operator fun get(index: Int): Char = chars[index]

    operator fun contains(char: Char): Boolean = lookup.get(char.code)

    fun toCharArray(): CharArray = chars.copyOf()
}
