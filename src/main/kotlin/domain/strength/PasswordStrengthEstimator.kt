package domain.strength

import domain.model.PasswordStrengthEstimate
import domain.model.PasswordType

interface PasswordStrengthEstimator {
    fun estimate(length: Int, poolSize: Int): PasswordStrengthEstimate

    fun estimate(length: Int, type: PasswordType): PasswordStrengthEstimate

    fun estimate(password: String, type: PasswordType): PasswordStrengthEstimate = estimate(password.length, type)
}
