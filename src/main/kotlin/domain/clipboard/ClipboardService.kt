package domain.clipboard

interface ClipboardService {
    fun copy(text: String): Result<Unit>
}
