package domain.generator

import domain.model.PasswordType

interface PasswordGenerator {
    fun generate(length: Int, type: PasswordType): String
}
