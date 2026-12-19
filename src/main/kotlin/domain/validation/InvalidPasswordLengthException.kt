package domain.validation

class InvalidPasswordLengthException(
    message: String,
    val isEmptyInput: Boolean = false,
) : IllegalArgumentException(message)
