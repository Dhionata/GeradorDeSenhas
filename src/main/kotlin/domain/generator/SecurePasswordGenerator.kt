package domain.generator

import domain.model.PasswordType

class SecurePasswordGenerator(
    private val poolProvider: CharacterPoolProvider,
    private val randomSource: RandomSource,
) : PasswordGenerator {

    override fun generate(length: Int, type: PasswordType): String {
        if (length <= 0) return ""
        val pool = poolProvider.getPool(type)
        val poolSize = pool.size
        if (poolSize == 0) return ""

        val chars = CharArray(length)
        for (i in 0 until length) {
            chars[i] = pool[randomSource.nextInt(poolSize)]
        }
        return String(chars)
    }
}
