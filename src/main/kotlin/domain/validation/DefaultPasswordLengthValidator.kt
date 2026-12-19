package domain.validation

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class DefaultPasswordLengthValidator(
    override val minLength: Int = DEFAULT_MIN_LENGTH,
    override val maxLength: Int = DEFAULT_MAX_LENGTH,
) : PasswordLengthValidator {

    init {
        require(minLength >= 1) { "minLength deve ser >= 1." }
        require(maxLength >= minLength) { "maxLength deve ser >= minLength." }
    }

    private val formattedMaxLength: String = run {
        val symbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR")).apply {
            groupingSeparator = '.'
        }
        DecimalFormat("#,###", symbols).format(maxLength)
    }

    override fun validate(rawLength: String): LengthValidationResult {
        val trimmed = rawLength.trim()
        if (trimmed.isEmpty()) {
            return InvalidPasswordLength(
                reason = "Informe a quantidade de caracteres.",
                isEmptyInput = true,
            )
        }

        if (!trimmed.all { it in '0'..'9' }) {
            return InvalidPasswordLength("Insira um número válido.")
        }

        val length = trimmed.toIntOrNull()
            ?: return InvalidPasswordLength("Máximo de $formattedMaxLength caracteres.")

        return validate(length)
    }

    override fun validate(length: Int): LengthValidationResult {
        if (length < minLength) {
            return InvalidPasswordLength("Tamanho deve ser >= $minLength.")
        }
        if (length > maxLength) {
            return InvalidPasswordLength("Máximo de $formattedMaxLength caracteres.")
        }
        return ValidPasswordLength(length)
    }

    companion object {
        const val DEFAULT_MIN_LENGTH: Int = 1
        const val DEFAULT_MAX_LENGTH: Int = 1_000_000
    }
}
