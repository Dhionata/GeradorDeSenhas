package app

import java.util.Properties

class ResourceAppVersionProvider(
    private val resourceName: String = DEFAULT_RESOURCE_NAME,
    private val fallbackVersion: String = DEFAULT_FALLBACK_VERSION,
) : AppVersionProvider {

    private val resolvedVersion: String by lazy(LazyThreadSafetyMode.PUBLICATION) {
        readFromProperties()
            ?: javaClass.`package`?.implementationVersion?.takeIf { it.isNotBlank() }
            ?: fallbackVersion
    }

    override fun getVersion(): String = resolvedVersion

    private fun readFromProperties(): String? {
        val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream(resourceName)
            ?: javaClass.classLoader?.getResourceAsStream(resourceName)
            ?: return null

        return stream.use { input ->
            val properties = Properties()
            properties.load(input)
            properties.getProperty(VERSION_PROPERTY_KEY)
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.startsWith("\${") }
        }
    }

    companion object {
        const val DEFAULT_RESOURCE_NAME: String = "version.properties"
        const val DEFAULT_FALLBACK_VERSION: String = "dev"
        private const val VERSION_PROPERTY_KEY: String = "app.version"
    }
}
