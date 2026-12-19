package support

import domain.generator.RandomSource

class DeterministicRandomSource(
    private val sequence: IntArray,
) : RandomSource {
    private var cursor: Int = 0

    override fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound deve ser > 0." }
        val value = sequence[cursor % sequence.size]
        cursor++
        return Math.floorMod(value, bound)
    }
}
