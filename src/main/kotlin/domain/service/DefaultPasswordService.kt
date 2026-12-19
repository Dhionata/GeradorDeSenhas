package domain.service

import domain.clipboard.ClipboardService
import domain.generator.PasswordGenerator
import domain.model.GeneratedPasswordResult
import domain.model.PasswordAnalysisResult
import domain.model.PasswordType
import domain.strength.PasswordAnalyzer
import domain.strength.PasswordStrengthEstimator
import domain.validation.InvalidPasswordLength
import domain.validation.InvalidPasswordLengthException
import domain.validation.PasswordLengthValidator
import domain.validation.ValidPasswordLength
import java.util.logging.Level
import java.util.logging.Logger

class DefaultPasswordService(
    private val validator: PasswordLengthValidator,
    private val generator: PasswordGenerator,
    private val strengthEstimator: PasswordStrengthEstimator,
    private val passwordAnalyzer: PasswordAnalyzer,
    private val clipboardService: ClipboardService,
    private val logger: Logger = Logger.getLogger(DefaultPasswordService::class.java.name),
) : PasswordService {

    override fun generate(
        lengthText: String,
        type: PasswordType,
        copyToClipboard: Boolean,
    ): Result<GeneratedPasswordResult> {
        val length = when (val validation = validator.validate(lengthText)) {
            is ValidPasswordLength -> validation.length
            is InvalidPasswordLength -> return Result.failure(
                InvalidPasswordLengthException(validation.reason, validation.isEmptyInput),
            )
        }

        return try {
            val password = generator.generate(length, type)
            val strength = strengthEstimator.estimate(length, type)

            var copied = false
            var clipboardError: String? = null

            if (copyToClipboard) {
                clipboardService.copy(password)
                    .onSuccess { copied = true }
                    .onFailure { error ->
                        clipboardError = error.message ?: "Não foi possível acessar a área de transferência."
                        logger.log(Level.WARNING, "Falha ao copiar senha para a área de transferência: $clipboardError")
                    }
            }

            logger.log(
                Level.INFO,
                "Senha ($type, tamanho=$length) gerada. Força: ${strength.level.label} (${strength.formattedCrackTime}).",
            )

            Result.success(
                GeneratedPasswordResult(
                    password = password,
                    type = type,
                    strength = strength,
                    copiedToClipboard = copied,
                    clipboardError = clipboardError,
                ),
            )
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "Erro inesperado ao gerar senha ($type, tamanho=$length).", e)
            Result.failure(e)
        }
    }

    override fun analyze(password: String): PasswordAnalysisResult = passwordAnalyzer.analyze(password)

    override fun copyToClipboard(password: String): Result<Unit> = clipboardService.copy(password)
}
