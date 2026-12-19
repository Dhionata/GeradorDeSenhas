package domain.validation

interface PasswordLengthValidator {
    val minLength: Int
    val maxLength: Int

    fun validate(rawLength: String): LengthValidationResult

    fun validate(length: Int): LengthValidationResult
}
