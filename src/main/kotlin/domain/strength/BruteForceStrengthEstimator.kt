package domain.strength

import domain.generator.CharacterPoolProvider
import domain.model.PasswordStrengthEstimate
import domain.model.PasswordType
import domain.model.StrengthLevel
import java.math.BigInteger
import kotlin.math.ln
import kotlin.math.log10

class BruteForceStrengthEstimator(
    private val poolProvider: CharacterPoolProvider,
    private val formatter: CrackTimeFormatter,
    private val attemptsPerSecond: Long = DEFAULT_ATTEMPTS_PER_SECOND,
) : PasswordStrengthEstimator {

    init {
        require(attemptsPerSecond > 0L) { "attemptsPerSecond deve ser > 0." }
    }

    private val attemptsPerSecondBigInt: BigInteger = BigInteger.valueOf(attemptsPerSecond)
    private val log10AttemptsPerSecond: Double = log10(attemptsPerSecond.toDouble())

    override fun estimate(length: Int, type: PasswordType): PasswordStrengthEstimate {
        return estimate(length, poolProvider.getPoolSize(type))
    }

    override fun estimate(length: Int, poolSize: Int): PasswordStrengthEstimate {
        if (length <= 0 || poolSize <= 1) {
            return PasswordStrengthEstimate(
                entropyBits = 0.0,
                formattedCrackTime = formatter.formatSeconds(BigInteger.ZERO),
                level = StrengthLevel.VERY_WEAK,
            )
        }

        val entropyBits = length.toDouble() * (ln(poolSize.toDouble()) / LN_2)
        val log10Combinations = length.toDouble() * log10(poolSize.toDouble())
        val log10Seconds = log10Combinations - log10AttemptsPerSecond
        val log10Years = log10Seconds - LOG10_SECONDS_PER_YEAR

        if (log10Combinations <= EXACT_LOG10_THRESHOLD || (log10Years < BILLION_YEARS_LOG10 && log10Combinations <= MAX_EXACT_LOG10)) {
            val combinations = BigInteger.valueOf(poolSize.toLong()).pow(length)
            val secondsToCrack = combinations.divide(attemptsPerSecondBigInt)
            return PasswordStrengthEstimate(
                entropyBits = entropyBits,
                formattedCrackTime = formatter.formatSeconds(secondsToCrack),
                level = classifyExactSeconds(secondsToCrack),
            )
        }

        return PasswordStrengthEstimate(
            entropyBits = entropyBits,
            formattedCrackTime = formatter.formatScientificYears(log10Years),
            level = classifyLog10Seconds(log10Seconds),
        )
    }

    private fun classifyExactSeconds(seconds: BigInteger): StrengthLevel = when {
        seconds < MINUTE_SECONDS -> StrengthLevel.VERY_WEAK
        seconds < DAY_SECONDS -> StrengthLevel.WEAK
        seconds < YEAR_SECONDS -> StrengthLevel.FAIR
        seconds < THOUSAND_YEARS_SECONDS -> StrengthLevel.STRONG
        else -> StrengthLevel.VERY_STRONG
    }

    private fun classifyLog10Seconds(log10Seconds: Double): StrengthLevel = when {
        log10Seconds < LOG10_MINUTE -> StrengthLevel.VERY_WEAK
        log10Seconds < LOG10_DAY -> StrengthLevel.WEAK
        log10Seconds < LOG10_YEAR -> StrengthLevel.FAIR
        log10Seconds < LOG10_THOUSAND_YEARS -> StrengthLevel.STRONG
        else -> StrengthLevel.VERY_STRONG
    }

    companion object {
        const val DEFAULT_ATTEMPTS_PER_SECOND: Long = 100_000_000_000L

        private const val EXACT_LOG10_THRESHOLD: Double = 30.0
        private const val MAX_EXACT_LOG10: Double = 50.0
        private const val BILLION_YEARS_LOG10: Double = 9.0
        private val LN_2: Double = ln(2.0)

        private val MINUTE_SECONDS: BigInteger = BigInteger.valueOf(60L)
        private val DAY_SECONDS: BigInteger = BigInteger.valueOf(86_400L)
        private val YEAR_SECONDS: BigInteger = BigInteger.valueOf(31_536_000L)
        private val THOUSAND_YEARS_SECONDS: BigInteger = YEAR_SECONDS.multiply(BigInteger.valueOf(1_000L))

        private val LOG10_MINUTE: Double = log10(60.0)
        private val LOG10_DAY: Double = log10(86_400.0)
        private val LOG10_YEAR: Double = log10(31_536_000.0)
        private val LOG10_SECONDS_PER_YEAR: Double = LOG10_YEAR
        private val LOG10_THOUSAND_YEARS: Double = log10(31_536_000_000.0)
    }
}
