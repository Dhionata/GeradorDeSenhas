package domain.strength

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

class DefaultPasswordPatternDetector : PasswordPatternDetector {

    override fun inspect(password: String): PasswordPatternReport {
        if (password.isEmpty()) {
            return PasswordPatternReport(effectiveLength = 0, warnings = emptyList())
        }

        val length = password.length
        val lower = password.lowercase(Locale.ROOT)
        val penalized = BooleanArray(length)
        val warnings = mutableListOf<String>()

        if (markRepeatedRuns(password, penalized)) {
            warnings.add("Evite repetir o mesmo caractere várias vezes seguidas")
        }

        if (markSequentialPatterns(lower, penalized)) {
            warnings.add("Contém sequência previsível (ex.: 123, abc ou teclado QWERTY)")
        }

        if (markCommonTerms(lower, penalized)) {
            warnings.add("Contém palavra ou padrão muito comum")
        }

        var penalizedCount = 0
        for (flag in penalized) {
            if (flag) penalizedCount++
        }

        var effectiveLength = max(1, length - penalizedCount)

        val uniqueCount = countUniqueChars(password)
        if (length >= 4 && uniqueCount <= 2) {
            effectiveLength = min(effectiveLength, uniqueCount)
            if (warnings.none { it.contains("repet") }) {
                warnings.add("Pouquíssima variedade de caracteres únicos")
            }
        } else if (length >= 6) {
            val uniqueRatio = uniqueCount.toDouble() / length.toDouble()
            if (uniqueRatio < LOW_UNIQUENESS_RATIO) {
                val diversityCap = max(1, ceil(uniqueCount * 1.5).toInt())
                effectiveLength = min(effectiveLength, diversityCap)
                if (warnings.none { it.contains("repet") || it.contains("variedade") }) {
                    warnings.add("Muitos caracteres repetidos reduzem a entropia real")
                }
            }
        }

        return PasswordPatternReport(
            effectiveLength = effectiveLength,
            warnings = warnings,
        )
    }

    private fun markRepeatedRuns(password: String, penalized: BooleanArray): Boolean {
        var found = false
        var runStart = 0

        for (i in 1..password.length) {
            val continuesRun = i < password.length && password[i] == password[runStart]
            if (!continuesRun) {
                val runLength = i - runStart
                if (runLength >= MIN_REPEATED_RUN) {
                    found = true
                    for (idx in (runStart + 1) until i) {
                        penalized[idx] = true
                    }
                }
                runStart = i
            }
        }
        return found
    }

    private fun markSequentialPatterns(lower: String, penalized: BooleanArray): Boolean {
        if (lower.length < MIN_SEQUENCE_LENGTH) return false
        val foundArithmetic = markArithmeticSequences(lower, penalized)
        val foundKeyboard = markKeyboardSequences(lower, penalized)
        return foundArithmetic || foundKeyboard
    }

    private fun markArithmeticSequences(lower: String, penalized: BooleanArray): Boolean {
        var found = false
        var i = 0
        while (i <= lower.length - MIN_SEQUENCE_LENGTH) {
            val first = lower[i]
            val second = lower[i + 1]
            val step = second.code - first.code
            if (abs(step) == 1 && isAsciiAlphaNum(first) && isAsciiAlphaNum(second)) {
                var end = i + 2
                while (
                    end < lower.length &&
                    isAsciiAlphaNum(lower[end]) &&
                    lower[end].code - lower[end - 1].code == step
                ) {
                    end++
                }
                if (end - i >= MIN_SEQUENCE_LENGTH) {
                    found = true
                    for (idx in (i + 1) until end) {
                        penalized[idx] = true
                    }
                    i = end
                    continue
                }
            }
            i++
        }
        return found
    }

    private fun markKeyboardSequences(lower: String, penalized: BooleanArray): Boolean {
        var found = false
        for (row in KEYBOARD_ROWS) {
            if (markRowMatches(lower, row, penalized)) found = true
            if (markRowMatches(lower, row.reversed(), penalized)) found = true
        }
        return found
    }

    private fun markRowMatches(lower: String, row: String, penalized: BooleanArray): Boolean {
        var found = false
        var i = 0
        while (i <= lower.length - MIN_KEYBOARD_SEQUENCE_LENGTH) {
            val posInRow = row.indexOf(lower[i])
            if (posInRow >= 0) {
                var matched = 1
                while (
                    i + matched < lower.length &&
                    posInRow + matched < row.length &&
                    lower[i + matched] == row[posInRow + matched]
                ) {
                    matched++
                }
                if (matched >= MIN_KEYBOARD_SEQUENCE_LENGTH) {
                    found = true
                    for (idx in (i + 1) until (i + matched)) {
                        penalized[idx] = true
                    }
                    i += matched
                    continue
                }
            }
            i++
        }
        return found
    }

    private fun markCommonTerms(lower: String, penalized: BooleanArray): Boolean {
        var found = false
        for (term in COMMON_TERMS) {
            var start = lower.indexOf(term)
            while (start >= 0) {
                found = true
                for (idx in (start + 1) until (start + term.length)) {
                    penalized[idx] = true
                }
                start = lower.indexOf(term, start + 1)
            }
        }
        return found
    }

    private fun countUniqueChars(password: String): Int {
        val seen = HashSet<Char>(min(password.length, 128))
        for (ch in password) {
            seen.add(ch)
        }
        return seen.size
    }

    private fun isAsciiAlphaNum(char: Char): Boolean {
        return char in 'a'..'z' || char in '0'..'9'
    }

    companion object {
        private const val MIN_REPEATED_RUN: Int = 3
        private const val MIN_SEQUENCE_LENGTH: Int = 3
        private const val MIN_KEYBOARD_SEQUENCE_LENGTH: Int = 4
        private const val LOW_UNIQUENESS_RATIO: Double = 0.40

        private val KEYBOARD_ROWS: List<String> = listOf(
            "qwertyuiop",
            "asdfghjklç",
            "zxcvbnm",
        )

        private val COMMON_TERMS: List<String> = listOf(
            "password",
            "senha",
            "admin",
            "qwerty",
            "letmein",
            "welcome",
            "brasil",
            "mudar",
            "teste",
            "root",
            "guest",
            "login",
            "master",
            "dragon",
            "iloveyou",
            "abc123",
            "123456",
            "000000",
        )
    }
}
