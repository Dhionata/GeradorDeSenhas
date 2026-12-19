package domain.validation

data class ValidPasswordLength(
    val length: Int,
) : LengthValidationResult
