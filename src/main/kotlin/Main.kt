import app.ApplicationDependencies
import ui.PasswordGeneratorFrame
import javax.swing.SwingUtilities

fun main() {
    val dependencies = ApplicationDependencies()
    SwingUtilities.invokeLater {
        dependencies.themeConfigurator.apply()
        val frame = PasswordGeneratorFrame(
            passwordService = dependencies.passwordService,
            lengthValidator = dependencies.lengthValidator,
            versionProvider = dependencies.versionProvider,
        )
        frame.isVisible = true
    }
}
