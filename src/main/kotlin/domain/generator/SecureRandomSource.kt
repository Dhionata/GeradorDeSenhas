package domain.generator

import java.security.SecureRandom

class SecureRandomSource : RandomSource {
    private val threadLocalRandom: ThreadLocal<SecureRandom> = ThreadLocal.withInitial { SecureRandom() }

    override fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound deve ser > 0." }
        return threadLocalRandom.get().nextInt(bound)
    }
}
