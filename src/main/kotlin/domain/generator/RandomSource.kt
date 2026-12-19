package domain.generator

interface RandomSource {
    fun nextInt(bound: Int): Int
}
