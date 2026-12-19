package domain.strength

import domain.model.PasswordAnalysisResult

interface PasswordAnalyzer {
    fun analyze(password: String): PasswordAnalysisResult
}
