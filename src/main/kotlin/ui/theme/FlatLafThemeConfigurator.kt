package ui.theme

import com.formdev.flatlaf.FlatDarkLaf
import java.util.logging.Level
import java.util.logging.Logger
import javax.swing.UIManager

class FlatLafThemeConfigurator(
    private val logger: Logger = Logger.getLogger(FlatLafThemeConfigurator::class.java.name),
) : ThemeConfigurator {

    override fun apply() {
        try {
            FlatDarkLaf.setup()
            val defaults = UIManager.getDefaults()
            defaults["Component.arc"] = 8
            defaults["Button.arc"] = 8
            defaults["TextComponent.arc"] = 8
            defaults["ProgressBar.arc"] = 8
            defaults["Component.focusWidth"] = 1
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Falha ao aplicar FlatDarkLaf; usando Look and Feel do sistema.", e)
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
            } catch (fallbackError: Exception) {
                logger.log(Level.WARNING, "Falha ao aplicar Look and Feel do sistema.", fallbackError)
            }
        }
    }
}
