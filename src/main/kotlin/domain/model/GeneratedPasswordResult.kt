package domain.model

data class GeneratedPasswordResult(
    val password: String,
    val type: PasswordType,
    val strength: PasswordStrengthEstimate,
    val copiedToClipboard: Boolean,
    val clipboardError: String? = null,
)
