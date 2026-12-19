package domain.validation

data class InvalidPasswordLength(
    val reason: String,
    val isEmptyInput: Boolean = false,
) : LengthValidationResult
