package ui

import domain.generator.DefaultCharacterPoolProvider
import domain.generator.SecurePasswordGenerator
import domain.model.PasswordType
import domain.service.DefaultPasswordService
import domain.strength.BruteForceStrengthEstimator
import domain.strength.DefaultPasswordPatternDetector
import domain.strength.ManualPasswordAnalyzer
import domain.strength.PortugueseCrackTimeFormatter
import domain.validation.DefaultPasswordLengthValidator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeFalse
import org.junit.jupiter.api.Test
import support.DeterministicRandomSource
import support.FakeClipboardService
import support.FixedVersionProvider
import java.awt.Component
import java.awt.Container
import java.awt.GraphicsEnvironment
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JLabel
import javax.swing.JPasswordField
import javax.swing.JTextArea
import javax.swing.JTextField
import javax.swing.SwingUtilities

class PasswordGeneratorFrameTest {

    @Test
    fun `frame generates password, analyzes typed password and toggles visibility`() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Teste de UI Swing requer ambiente gráfico (ou Xvfb).")

        val poolProvider = DefaultCharacterPoolProvider()
        val validator = DefaultPasswordLengthValidator()
        val clipboard = FakeClipboardService()
        val generator = SecurePasswordGenerator(poolProvider, DeterministicRandomSource(intArrayOf(0, 1, 2, 3)))
        val formatter = PortugueseCrackTimeFormatter()
        val estimator = BruteForceStrengthEstimator(poolProvider, formatter)
        val analyzer = ManualPasswordAnalyzer(poolProvider, DefaultPasswordPatternDetector(), estimator, formatter)
        val service = DefaultPasswordService(validator, generator, estimator, analyzer, clipboard)

        lateinit var frame: PasswordGeneratorFrame
        SwingUtilities.invokeAndWait {
            frame = PasswordGeneratorFrame(
                passwordService = service,
                lengthValidator = validator,
                versionProvider = FixedVersionProvider("2.3.4.5"),
                debounceDelayMillis = 10,
                analysisDebounceDelayMillis = 10,
            )
            frame.isVisible = true
        }

        try {
            val lengthField = findByName<JTextField>(frame, "lengthField")
            val typeComboBox = findByName<JComboBox<*>>(frame, "typeComboBox")
            val passwordField = findByName<JPasswordField>(frame, "passwordField")
            val toggleButton = findByName<JButton>(frame, "toggleVisibilityButton")
            val clearButton = findByName<JButton>(frame, "clearButton")
            val strengthLabel = findByName<JLabel>(frame, "strengthLabel")
            val detailsArea = findByName<JTextArea>(frame, "analysisDetailsArea")
            val statusLabel = findByName<JLabel>(frame, "statusLabel")
            val versionLabel = findByName<JLabel>(frame, "versionLabel")

            // 1. Modo gerador
            SwingUtilities.invokeAndWait {
                assertEquals("v2.3.4.5", versionLabel.text)
                assertTrue(toggleButton.isEnabled)
                typeComboBox.selectedItem = PasswordType.NUMBERS
                lengthField.text = "4"
                frame.triggerGenerationNow()
            }

            waitUntil(timeoutMillis = 3_000L) {
                var ready = false
                SwingUtilities.invokeAndWait {
                    ready = String(passwordField.password) == "0123" && statusLabel.text.contains("Copiada")
                }
                ready
            }

            assertEquals("0123", clipboard.lastCopiedText)

            // 2. Alternância Mostrar/Ocultar via echoChar
            SwingUtilities.invokeAndWait {
                assertNotEquals(0.toChar(), passwordField.echoChar)
                toggleButton.doClick()
                assertEquals(0.toChar(), passwordField.echoChar)
                assertEquals("Ocultar", toggleButton.text)
            }

            // 3. Digitação manual de senha fraca diretamente no campo
            SwingUtilities.invokeAndWait {
                passwordField.text = "123456"
                frame.triggerManualAnalysisNow()
            }

            waitUntil(timeoutMillis = 3_000L) {
                var ready = false
                SwingUtilities.invokeAndWait {
                    ready = statusLabel.text.contains("Analisando senha digitada (6 caracteres)") &&
                        strengthLabel.text.startsWith("Muito fraca") &&
                        detailsArea.text.contains("sequência")
                }
                ready
            }

            // Clipboard não deve ter sido sobrescrito ao digitar manualmente
            assertEquals("0123", clipboard.lastCopiedText)

            // 4. Digitação manual de senha forte diretamente no campo
            SwingUtilities.invokeAndWait {
                passwordField.text = "K9#mP2\$vL8!qR5@z"
                frame.triggerManualAnalysisNow()
            }

            waitUntil(timeoutMillis = 3_000L) {
                var ready = false
                SwingUtilities.invokeAndWait {
                    ready = statusLabel.text.contains("16 caracteres") &&
                        strengthLabel.text.startsWith("Muito forte") &&
                        detailsArea.text.contains("Categorias detectadas")
                }
                ready
            }

            // 5. Botão Limpar reseta tudo
            SwingUtilities.invokeAndWait {
                clearButton.doClick()
                assertEquals("", lengthField.text)
                assertEquals("", String(passwordField.password))
                assertTrue(passwordField.isEditable)
            }
        } finally {
            SwingUtilities.invokeAndWait {
                frame.dispose()
            }
        }
    }

    private fun waitUntil(timeoutMillis: Long, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(25L)
        }
        assertTrue(condition(), "Condição de UI não foi satisfeita em ${timeoutMillis}ms.")
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Component> findByName(container: Container, targetName: String): T {
        val queue = ArrayDeque<Component>()
        queue.add(container)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current.name == targetName) {
                return current as T
            }
            if (current is Container) {
                queue.addAll(current.components)
            }
        }
        error("Componente '$targetName' não encontrado na árvore Swing.")
    }
}
