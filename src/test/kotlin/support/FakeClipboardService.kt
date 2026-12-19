package support

import domain.clipboard.ClipboardService

class FakeClipboardService(
    var failure: Throwable? = null,
) : ClipboardService {
    var lastCopiedText: String? = null
        private set
    var copyCallCount: Int = 0
        private set

    override fun copy(text: String): Result<Unit> {
        copyCallCount++
        val configuredFailure = failure
        if (configuredFailure != null) {
            return Result.failure(configuredFailure)
        }
        lastCopiedText = text
        return Result.success(Unit)
    }
}
