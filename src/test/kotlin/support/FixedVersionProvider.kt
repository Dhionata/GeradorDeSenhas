package support

import app.AppVersionProvider

class FixedVersionProvider(
    private val version: String = "1.2.3.4",
) : AppVersionProvider {
    override fun getVersion(): String = version
}
