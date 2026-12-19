package app

import domain.clipboard.ClipboardService
import domain.generator.CharacterPoolProvider
import domain.generator.DefaultCharacterPoolProvider
import domain.generator.PasswordGenerator
import domain.generator.RandomSource
import domain.generator.SecurePasswordGenerator
import domain.generator.SecureRandomSource
import domain.service.DefaultPasswordService
import domain.service.PasswordService
import domain.strength.BruteForceStrengthEstimator
import domain.strength.CrackTimeFormatter
import domain.strength.DefaultPasswordPatternDetector
import domain.strength.ManualPasswordAnalyzer
import domain.strength.PasswordAnalyzer
import domain.strength.PasswordPatternDetector
import domain.strength.PasswordStrengthEstimator
import domain.strength.PortugueseCrackTimeFormatter
import domain.validation.DefaultPasswordLengthValidator
import domain.validation.PasswordLengthValidator
import infrastructure.clipboard.SystemClipboardService
import ui.theme.FlatLafThemeConfigurator
import ui.theme.ThemeConfigurator

class ApplicationDependencies {
    val themeConfigurator: ThemeConfigurator by lazy { FlatLafThemeConfigurator() }
    val versionProvider: AppVersionProvider by lazy { ResourceAppVersionProvider() }
    val lengthValidator: PasswordLengthValidator by lazy { DefaultPasswordLengthValidator() }
    val randomSource: RandomSource by lazy { SecureRandomSource() }
    val characterPoolProvider: CharacterPoolProvider by lazy { DefaultCharacterPoolProvider() }
    val passwordGenerator: PasswordGenerator by lazy {
        SecurePasswordGenerator(characterPoolProvider, randomSource)
    }
    val crackTimeFormatter: CrackTimeFormatter by lazy { PortugueseCrackTimeFormatter() }
    val strengthEstimator: PasswordStrengthEstimator by lazy {
        BruteForceStrengthEstimator(characterPoolProvider, crackTimeFormatter)
    }
    val passwordPatternDetector: PasswordPatternDetector by lazy { DefaultPasswordPatternDetector() }
    val passwordAnalyzer: PasswordAnalyzer by lazy {
        ManualPasswordAnalyzer(
            poolProvider = characterPoolProvider,
            patternDetector = passwordPatternDetector,
            strengthEstimator = strengthEstimator,
            crackTimeFormatter = crackTimeFormatter,
        )
    }
    val clipboardService: ClipboardService by lazy { SystemClipboardService() }
    val passwordService: PasswordService by lazy {
        DefaultPasswordService(
            validator = lengthValidator,
            generator = passwordGenerator,
            strengthEstimator = strengthEstimator,
            passwordAnalyzer = passwordAnalyzer,
            clipboardService = clipboardService,
        )
    }
}
