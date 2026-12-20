package ui

import app.AppVersionProvider
import domain.model.GeneratedPasswordResult
import domain.model.PasswordAnalysisResult
import domain.model.PasswordType
import domain.model.StrengthLevel
import domain.service.PasswordService
import domain.validation.InvalidPasswordLengthException
import domain.validation.PasswordLengthValidator
import ui.components.DigitsOnlyDocumentFilter
import ui.components.PasswordTypeListCellRenderer
import ui.components.SimpleDocumentListener
import ui.theme.UiPalette
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JPasswordField
import javax.swing.JProgressBar
import javax.swing.JTextArea
import javax.swing.JTextField
import javax.swing.SwingUtilities
import javax.swing.Timer
import javax.swing.border.EmptyBorder
import javax.swing.text.AbstractDocument
import kotlin.math.roundToLong

class PasswordGeneratorFrame(
    private val passwordService: PasswordService,
    private val lengthValidator: PasswordLengthValidator,
    private val versionProvider: AppVersionProvider,
    private val previewFormatter: PasswordPreviewFormatter = PasswordPreviewFormatter(),
    debounceDelayMillis: Int = DEFAULT_DEBOUNCE_DELAY_MILLIS,
    analysisDebounceDelayMillis: Int = DEFAULT_ANALYSIS_DEBOUNCE_DELAY_MILLIS,
) : JFrame("Gerador de Senhas") {

    private val rootPanel = JPanel(BorderLayout(15, 12))
    private val lengthField = JTextField().apply { name = "lengthField" }
    private val typeComboBox = JComboBox(PasswordType.entries.toTypedArray()).apply { name = "typeComboBox" }
    private val passwordField = JPasswordField().apply {
        name = "passwordField"
        echoChar = MASK_CHAR
    }
    private val toggleVisibilityButton = JButton("Mostrar").apply {
        name = "toggleVisibilityButton"
        isEnabled = true
    }
    private val clearButton = JButton("Limpar").apply {
        name = "clearButton"
        isEnabled = false
    }
    private val copyButton = JButton("Copiar").apply {
        name = "copyButton"
        isEnabled = false
    }
    private val regenerateButton = JButton("Nova senha").apply {
        name = "regenerateButton"
        isEnabled = false
    }
    private val strengthBar = JProgressBar(0, 100).apply {
        name = "strengthBar"
        value = 0
        isStringPainted = false
        preferredSize = Dimension(0, 8)
    }
    private val strengthLabel = JLabel(" ", JLabel.LEFT).apply { name = "strengthLabel" }
    private val analysisDetailsArea = JTextArea(2, 40).apply {
        name = "analysisDetailsArea"
        isEditable = false
        isOpaque = false
        isFocusable = false
        lineWrap = true
        wrapStyleWord = true
        border = null
        text = ""
    }
    private val statusLabel = JLabel(WAITING_STATUS_TEXT, JLabel.LEFT).apply { name = "statusLabel" }
    private val versionLabel = JLabel("v${versionProvider.getVersion()}", JLabel.RIGHT).apply { name = "versionLabel" }

    private val requestSequence = AtomicLong(0L)
    private val workerExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "password-generator-worker").apply {
            isDaemon = true
        }
    }
    private val generationDebounceTimer = Timer(debounceDelayMillis) { triggerGenerationNow() }.apply {
        isRepeats = false
    }
    private val analysisDebounceTimer = Timer(analysisDebounceDelayMillis) { triggerManualAnalysisNow() }.apply {
        isRepeats = false
    }

    private val integerFormatterSymbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR")).apply {
        groupingSeparator = '.'
    }

    private var currentPassword: String? = null
    private var isPasswordVisible: Boolean = false
    private var isUpdatingProgrammatically: Boolean = false
    private var isTruncatedGeneratedPreview: Boolean = false
    private var isGeneratedMode: Boolean = false

    init {
        configureWindow()
        buildLayout()
        configureInputFilter()
        registerListeners()
        pack()
        minimumSize = Dimension(580, 500)
        setLocationRelativeTo(null)
    }

    private fun configureWindow() {
        defaultCloseOperation = DISPOSE_ON_CLOSE
        AppWindowIconLoader.applyTo(this)
        contentPane = rootPanel
        addWindowListener(
            object : WindowAdapter() {
                override fun windowOpened(e: WindowEvent) {
                    lengthField.requestFocusInWindow()
                }

                override fun windowClosed(e: WindowEvent) {
                    shutdownResources()
                }
            },
        )
    }

    private fun buildLayout() {
        rootPanel.border = EmptyBorder(24, 28, 18, 28)
        rootPanel.background = UiPalette.background

        rootPanel.add(buildHeaderPanel(), BorderLayout.NORTH)
        rootPanel.add(buildCenterPanel(), BorderLayout.CENTER)
        rootPanel.add(buildFooterPanel(), BorderLayout.SOUTH)
    }

    private fun buildHeaderPanel(): JPanel {
        val headerPanel = JPanel(BorderLayout(0, 4)).apply {
            isOpaque = false
        }

        val titleLabel = JLabel("Gerador de Senhas", JLabel.CENTER).apply {
            font = UiPalette.titleFont
            foreground = UiPalette.textPrimary
        }

        val subtitleLabel = JLabel("Gere senhas seguras ou digite/cole uma senha para analisar a força", JLabel.CENTER).apply {
            font = UiPalette.subtitleFont
            foreground = UiPalette.textSecondary
        }

        headerPanel.add(titleLabel, BorderLayout.NORTH)
        headerPanel.add(subtitleLabel, BorderLayout.SOUTH)
        return headerPanel
    }

    private fun buildCenterPanel(): JPanel {
        val centerPanel = JPanel(GridBagLayout()).apply {
            isOpaque = false
        }
        val gbc = GridBagConstraints().apply {
            fill = GridBagConstraints.HORIZONTAL
            weightx = 1.0
            gridx = 0
        }

        val maxFormatted = formatInteger(lengthValidator.maxLength.toLong())
        lengthField.font = UiPalette.inputFont
        lengthField.toolTipText = "Digite um número entre ${lengthValidator.minLength} e $maxFormatted"
        lengthField.putClientProperty("JTextField.placeholderText", "Ex.: 16 (máx. $maxFormatted)")

        typeComboBox.font = UiPalette.inputFont
        typeComboBox.renderer = PasswordTypeListCellRenderer()
        typeComboBox.selectedItem = PasswordType.LETTERS_NUMBERS_SPECIALS

        passwordField.font = UiPalette.previewFont
        passwordField.toolTipText = DEFAULT_PASSWORD_TOOLTIP
        passwordField.putClientProperty(
            "JTextField.placeholderText",
            "Digite ou cole uma senha para analisar, ou gere acima",
        )

        var row = 0
        addLabeledField(centerPanel, gbc, "Quantidade de caracteres:", lengthField, row)
        row += 2

        addLabeledField(centerPanel, gbc, "Tipo de caracteres permitidos:", typeComboBox, row)
        row += 2

        addLabeledField(centerPanel, gbc, "Senha (gerada ou digite para analisar):", passwordField, row)
        row += 2

        gbc.gridy = row++
        gbc.insets = Insets(4, 0, 10, 0)
        centerPanel.add(buildActionsPanel(), gbc)

        gbc.gridy = row++
        gbc.insets = Insets(6, 0, 4, 0)
        centerPanel.add(strengthBar, gbc)

        strengthLabel.font = UiPalette.strengthFont
        strengthLabel.foreground = UiPalette.textSecondary
        gbc.gridy = row++
        gbc.insets = Insets(0, 0, 4, 0)
        centerPanel.add(strengthLabel, gbc)

        analysisDetailsArea.font = UiPalette.detailsFont
        analysisDetailsArea.foreground = UiPalette.textSecondary
        gbc.gridy = row
        gbc.insets = Insets(0, 0, 4, 0)
        centerPanel.add(analysisDetailsArea, gbc)

        return centerPanel
    }

    private fun buildActionsPanel(): JPanel {
        val actionsPanel = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 0)).apply {
            isOpaque = false
        }

        toggleVisibilityButton.font = UiPalette.buttonFont
        clearButton.font = UiPalette.buttonFont
        copyButton.font = UiPalette.buttonFont
        regenerateButton.font = UiPalette.buttonFont

        actionsPanel.add(toggleVisibilityButton)
        actionsPanel.add(clearButton)
        actionsPanel.add(copyButton)
        actionsPanel.add(regenerateButton)
        return actionsPanel
    }

    private fun buildFooterPanel(): JPanel {
        val footerPanel = JPanel(BorderLayout(12, 0)).apply {
            isOpaque = false
            border = EmptyBorder(8, 0, 0, 0)
        }

        statusLabel.font = UiPalette.statusFont
        statusLabel.foreground = UiPalette.textSecondary

        versionLabel.font = UiPalette.versionFont
        versionLabel.foreground = UiPalette.textMuted

        footerPanel.add(statusLabel, BorderLayout.CENTER)
        footerPanel.add(versionLabel, BorderLayout.EAST)
        return footerPanel
    }

    private fun addLabeledField(
        parent: JPanel,
        gbc: GridBagConstraints,
        labelText: String,
        component: JComponent,
        startRow: Int,
    ) {
        gbc.gridy = startRow
        gbc.insets = Insets(8, 0, 4, 0)
        parent.add(
            JLabel(labelText).apply {
                font = UiPalette.labelFont
                foreground = UiPalette.textPrimary
            },
            gbc,
        )

        gbc.gridy = startRow + 1
        gbc.insets = Insets(0, 0, 6, 0)
        parent.add(component, gbc)
    }

    private fun configureInputFilter() {
        val maxDigits = lengthValidator.maxLength.toString().length
        (lengthField.document as? AbstractDocument)?.documentFilter = DigitsOnlyDocumentFilter(maxDigits)
    }

    private fun registerListeners() {
        lengthField.document.addDocumentListener(SimpleDocumentListener(::onLengthFieldChanged))
        lengthField.addActionListener { triggerGenerationNow() }

        passwordField.document.addDocumentListener(SimpleDocumentListener(::onPasswordFieldChanged))
        passwordField.addActionListener { triggerManualAnalysisNow() }

        typeComboBox.addActionListener {
            if (lengthField.text.isNotBlank()) {
                triggerGenerationNow()
            }
        }
        regenerateButton.addActionListener { triggerGenerationNow() }
        copyButton.addActionListener { copyCurrentPassword() }
        clearButton.addActionListener { clearAllFields() }
        toggleVisibilityButton.addActionListener { togglePasswordVisibility() }
    }

    private fun onLengthFieldChanged() {
        if (isUpdatingProgrammatically) return
        updateClearButtonState()

        if (lengthField.text.isBlank()) {
            generationDebounceTimer.stop()
            regenerateButton.isEnabled = false
            if (isGeneratedMode) {
                requestSequence.incrementAndGet()
                resetToWaitingState()
            }
            return
        }

        analysisDebounceTimer.stop()
        generationDebounceTimer.restart()
    }

    private fun onPasswordFieldChanged() {
        if (isUpdatingProgrammatically) return

        generationDebounceTimer.stop()
        isGeneratedMode = false
        isTruncatedGeneratedPreview = false
        passwordField.isEditable = true
        passwordField.toolTipText = DEFAULT_PASSWORD_TOOLTIP
        applyDirectEchoChar()
        updateClearButtonState()

        if (passwordField.document.length == 0) {
            analysisDebounceTimer.stop()
            requestSequence.incrementAndGet()
            currentPassword = null
            copyButton.isEnabled = false
            clearStrengthIndicators()
            statusLabel.text = WAITING_STATUS_TEXT
            statusLabel.foreground = UiPalette.textSecondary
            return
        }

        analysisDebounceTimer.restart()
    }

    internal fun triggerGenerationNow() {
        generationDebounceTimer.stop()
        analysisDebounceTimer.stop()

        val lengthText = lengthField.text
        if (lengthText.isBlank()) {
            requestSequence.incrementAndGet()
            resetToWaitingState()
            return
        }

        val selectedType = typeComboBox.selectedItem as? PasswordType ?: return
        val requestId = requestSequence.incrementAndGet()
        isGeneratedMode = true

        statusLabel.text = "Gerando senha..."
        statusLabel.foreground = UiPalette.info

        if (workerExecutor.isShutdown) return

        workerExecutor.execute {
            val result = passwordService.generate(lengthText, selectedType, copyToClipboard = true)
            SwingUtilities.invokeLater {
                if (requestId != requestSequence.get() || !isDisplayable) {
                    return@invokeLater
                }
                result
                    .onSuccess(::renderGeneratedSuccess)
                    .onFailure(::renderGenerationFailure)
            }
        }
    }

    internal fun triggerManualAnalysisNow() {
        analysisDebounceTimer.stop()
        generationDebounceTimer.stop()

        if (isTruncatedGeneratedPreview) return

        val chars = passwordField.password
        val typedPassword = String(chars)
        chars.fill('\u0000')

        if (typedPassword.isEmpty()) {
            requestSequence.incrementAndGet()
            currentPassword = null
            copyButton.isEnabled = false
            clearStrengthIndicators()
            statusLabel.text = WAITING_STATUS_TEXT
            statusLabel.foreground = UiPalette.textSecondary
            updateClearButtonState()
            return
        }

        isGeneratedMode = false
        currentPassword = typedPassword
        copyButton.isEnabled = true
        updateClearButtonState()

        val requestId = requestSequence.incrementAndGet()
        if (workerExecutor.isShutdown) return

        workerExecutor.execute {
            val analysis = passwordService.analyze(typedPassword)
            SwingUtilities.invokeLater {
                if (requestId != requestSequence.get() || !isDisplayable) {
                    return@invokeLater
                }
                renderManualAnalysis(analysis)
            }
        }
    }

    private fun renderGeneratedSuccess(result: GeneratedPasswordResult) {
        isGeneratedMode = true
        currentPassword = result.password

        if (result.password.length <= MAX_EDITABLE_PASSWORD_LENGTH) {
            isTruncatedGeneratedPreview = false
            passwordField.isEditable = true
            passwordField.toolTipText = DEFAULT_PASSWORD_TOOLTIP
            updatePasswordFieldProgrammatically(result.password)
            applyDirectEchoChar()
        } else {
            isTruncatedGeneratedPreview = true
            passwordField.isEditable = false
            passwordField.toolTipText = TRUNCATED_PASSWORD_TOOLTIP
            passwordField.echoChar = 0.toChar()
            updatePasswordFieldProgrammatically(previewFormatter.format(result.password, isPasswordVisible))
        }

        copyButton.isEnabled = true
        regenerateButton.isEnabled = lengthField.text.isNotBlank()
        updateClearButtonState()

        val estimate = result.strength
        val strengthColor = UiPalette.colorFor(estimate.level)
        strengthBar.value = estimate.level.progressPercent
        strengthBar.foreground = strengthColor

        val entropyFormatted = formatInteger(estimate.entropyBits.roundToLong())
        strengthLabel.text =
            "${estimate.level.label} • Tempo estimado: ${estimate.formattedCrackTime} • ~$entropyFormatted bits"
        strengthLabel.foreground = strengthColor

        val charWord = if (result.password.length == 1) "caractere" else "caracteres"
        analysisDetailsArea.text =
            "Modo gerador • ${result.type.description} (${formatInteger(result.password.length.toLong())} $charWord)"
        analysisDetailsArea.foreground = UiPalette.textSecondary

        if (result.copiedToClipboard) {
            statusLabel.text = "✓ Copiada para a área de transferência!"
            statusLabel.foreground = UiPalette.success
        } else {
            val errorDetail = result.clipboardError ?: "tente clicar em Copiar."
            statusLabel.text = "⚠ Senha gerada, mas não copiada: $errorDetail"
            statusLabel.foreground = UiPalette.warning
        }
    }

    private fun renderManualAnalysis(analysis: PasswordAnalysisResult) {
        val estimate = analysis.strength
        val strengthColor = UiPalette.colorFor(estimate.level)
        strengthBar.value = estimate.level.progressPercent
        strengthBar.foreground = strengthColor

        val entropyFormatted = formatInteger(estimate.entropyBits.roundToLong())
        strengthLabel.text =
            "${estimate.level.label} • Tempo estimado: ${estimate.formattedCrackTime} • ~$entropyFormatted bits"
        strengthLabel.foreground = strengthColor

        val categoriesText = if (analysis.detectedCategories.isEmpty()) {
            "Nenhuma categoria"
        } else {
            analysis.detectedCategories.joinToString(", ")
        }

        if (analysis.warnings.isNotEmpty()) {
            analysisDetailsArea.text =
                "⚠ ${analysis.warnings.joinToString(" • ")} | Detectado: $categoriesText"
            analysisDetailsArea.foreground = if (estimate.level == StrengthLevel.VERY_WEAK) {
                UiPalette.error
            } else {
                UiPalette.warning
            }
        } else {
            analysisDetailsArea.text =
                "✓ Categorias detectadas: $categoriesText (pool efetivo: ${formatInteger(analysis.effectivePoolSize.toLong())})"
            analysisDetailsArea.foreground = if (estimate.level >= StrengthLevel.STRONG) {
                UiPalette.success
            } else {
                UiPalette.textSecondary
            }
        }

        val charWord = if (analysis.length == 1) "caractere" else "caracteres"
        statusLabel.text = "Analisando senha digitada (${formatInteger(analysis.length.toLong())} $charWord)"
        statusLabel.foreground = UiPalette.info
    }

    private fun renderGenerationFailure(error: Throwable) {
        currentPassword = null
        isTruncatedGeneratedPreview = false
        passwordField.isEditable = true
        passwordField.toolTipText = DEFAULT_PASSWORD_TOOLTIP
        updatePasswordFieldProgrammatically("")
        applyDirectEchoChar()

        copyButton.isEnabled = false
        regenerateButton.isEnabled = false
        clearStrengthIndicators()
        updateClearButtonState()

        if (error is InvalidPasswordLengthException && error.isEmptyInput) {
            statusLabel.text = WAITING_STATUS_TEXT
            statusLabel.foreground = UiPalette.textSecondary
        } else {
            statusLabel.text = error.message ?: "Erro ao gerar senha."
            statusLabel.foreground = UiPalette.error
        }
    }

    private fun resetToWaitingState() {
        currentPassword = null
        isGeneratedMode = false
        isTruncatedGeneratedPreview = false
        passwordField.isEditable = true
        passwordField.toolTipText = DEFAULT_PASSWORD_TOOLTIP
        updatePasswordFieldProgrammatically("")
        applyDirectEchoChar()

        copyButton.isEnabled = false
        regenerateButton.isEnabled = lengthField.text.isNotBlank()
        clearStrengthIndicators()
        statusLabel.text = WAITING_STATUS_TEXT
        statusLabel.foreground = UiPalette.textSecondary
        updateClearButtonState()
    }

    private fun clearAllFields() {
        generationDebounceTimer.stop()
        analysisDebounceTimer.stop()
        requestSequence.incrementAndGet()

        isUpdatingProgrammatically = true
        try {
            lengthField.text = ""
            passwordField.text = ""
        } finally {
            isUpdatingProgrammatically = false
        }

        resetToWaitingState()
        passwordField.requestFocusInWindow()
    }

    private fun clearStrengthIndicators() {
        strengthBar.value = 0
        strengthLabel.text = " "
        analysisDetailsArea.text = ""
        analysisDetailsArea.foreground = UiPalette.textSecondary
    }

    private fun copyCurrentPassword() {
        val password = currentPassword ?: return
        passwordService.copyToClipboard(password)
            .onSuccess {
                statusLabel.text = "✓ Copiada para a área de transferência!"
                statusLabel.foreground = UiPalette.success
            }
            .onFailure { error ->
                statusLabel.text = "⚠ Falha ao copiar: ${error.message ?: "erro desconhecido"}"
                statusLabel.foreground = UiPalette.warning
            }
    }

    private fun togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible
        toggleVisibilityButton.text = if (isPasswordVisible) "Ocultar" else "Mostrar"

        if (isTruncatedGeneratedPreview) {
            passwordField.echoChar = 0.toChar()
            updatePasswordFieldProgrammatically(previewFormatter.format(currentPassword, isPasswordVisible))
        } else {
            applyDirectEchoChar()
        }
    }

    private fun applyDirectEchoChar() {
        passwordField.echoChar = if (isPasswordVisible) 0.toChar() else MASK_CHAR
    }

    private fun updatePasswordFieldProgrammatically(text: String) {
        isUpdatingProgrammatically = true
        try {
            passwordField.text = text
            passwordField.caretPosition = 0
        } finally {
            isUpdatingProgrammatically = false
        }
    }

    private fun updateClearButtonState() {
        clearButton.isEnabled = lengthField.text.isNotEmpty() || passwordField.document.length > 0
    }

    private fun formatInteger(value: Long): String = DecimalFormat("#,###", integerFormatterSymbols).format(value)

    private fun shutdownResources() {
        generationDebounceTimer.stop()
        analysisDebounceTimer.stop()
        currentPassword = null
        workerExecutor.shutdownNow()
    }

    companion object {
        const val DEFAULT_DEBOUNCE_DELAY_MILLIS: Int = 150
        const val DEFAULT_ANALYSIS_DEBOUNCE_DELAY_MILLIS: Int = 60
        const val MAX_EDITABLE_PASSWORD_LENGTH: Int = 4_096
        private const val MASK_CHAR: Char = '•'
        private const val WAITING_STATUS_TEXT: String = "Aguardando entrada..."
        private const val DEFAULT_PASSWORD_TOOLTIP: String =
            "Digite ou cole uma senha aqui para analisar a força em tempo real"
        private const val TRUNCATED_PASSWORD_TOOLTIP: String =
            "Prévia resumida para senhas muito grandes. Clique em Limpar para digitar uma senha manual."
    }
}
