package infrastructure.clipboard

import domain.clipboard.ClipboardService
import java.awt.HeadlessException
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

class SystemClipboardService(
    private val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    private val retryDelayMillis: Long = DEFAULT_RETRY_DELAY_MILLIS,
) : ClipboardService {

    init {
        require(maxAttempts >= 1) { "maxAttempts deve ser >= 1." }
        require(retryDelayMillis >= 0L) { "retryDelayMillis deve ser >= 0." }
    }

    override fun copy(text: String): Result<Unit> {
        var lastError: Exception? = null
        val selection = StringSelection(text)

        for (attempt in 1..maxAttempts) {
            try {
                Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
                return Result.success(Unit)
            } catch (e: HeadlessException) {
                return Result.failure(IllegalStateException("Área de transferência indisponível em modo headless.", e))
            } catch (e: IllegalStateException) {
                lastError = e
                if (attempt < maxAttempts && retryDelayMillis > 0L) {
                    try {
                        Thread.sleep(retryDelayMillis)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        return Result.failure(e)
                    }
                }
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }

        return Result.failure(
            IllegalStateException(
                "Área de transferência temporariamente ocupada por outro aplicativo.",
                lastError,
            ),
        )
    }

    companion object {
        const val DEFAULT_MAX_ATTEMPTS: Int = 3
        const val DEFAULT_RETRY_DELAY_MILLIS: Long = 25L
    }
}
