package domain.service

import domain.model.GeneratedPasswordResult
import domain.model.PasswordAnalysisResult
import domain.model.PasswordType

interface PasswordService {
    fun generate(
        lengthText: String,
        type: PasswordType,
        copyToClipboard: Boolean = true,
    ): Result<GeneratedPasswordResult>

    fun analyze(password: String): PasswordAnalysisResult

    fun copyToClipboard(password: String): Result<Unit>
}
