package domain.strength

import java.math.BigInteger

interface CrackTimeFormatter {
    fun formatSeconds(seconds: BigInteger): String

    fun formatScientificYears(log10Years: Double): String
}
