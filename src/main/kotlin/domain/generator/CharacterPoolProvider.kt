package domain.generator

import domain.model.CharacterCategory
import domain.model.CharacterPool
import domain.model.PasswordType

interface CharacterPoolProvider {
    fun getPool(category: CharacterCategory): CharacterPool

    fun getPool(type: PasswordType): CharacterPool

    fun getPoolSize(type: PasswordType): Int
}
