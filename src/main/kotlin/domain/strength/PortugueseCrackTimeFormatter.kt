package domain.strength

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round

class PortugueseCrackTimeFormatter : CrackTimeFormatter {
    private val groupingSymbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR")).apply {
        groupingSeparator = '.'
    }

    override fun formatSeconds(seconds: BigInteger): String {
        return when {
            seconds < BigInteger.ONE -> "Instantâneo"
            seconds < MINUTE_SECONDS -> formatUnit(seconds, "segundo", "segundos")
            seconds < HOUR_SECONDS -> formatUnit(seconds / MINUTE_SECONDS, "minuto", "minutos")
            seconds < DAY_SECONDS -> formatUnit(seconds / HOUR_SECONDS, "hora", "horas")
            seconds < YEAR_SECONDS -> formatUnit(seconds / DAY_SECONDS, "dia", "dias")
            else -> {
                val years = seconds / YEAR_SECONDS
                if (years < BILLION_YEARS) {
                    formatUnit(years, "ano", "anos")
                } else {
                    "${formatScientific(years)} anos"
                }
            }
        }
    }

    override fun formatScientificYears(log10Years: Double): String {
        var exponent = floor(log10Years).toLong()
        val rawMantissa = 10.0.pow(log10Years - exponent)
        var roundedMantissa = round(rawMantissa * 1000.0) / 1000.0
        if (roundedMantissa >= 10.0) {
            roundedMantissa = 1.0
            exponent += 1
        }
        return String.format(Locale.US, "%.3fe+%d anos", roundedMantissa, exponent)
    }

    private fun formatUnit(value: BigInteger, singular: String, plural: String): String {
        val unit = if (value == BigInteger.ONE) singular else plural
        return "${formatNumber(value)} $unit"
    }

    private fun formatNumber(number: BigInteger): String {
        return DecimalFormat("#,###", groupingSymbols).format(number)
    }

    private fun formatScientific(number: BigInteger): String {
        val raw = number.toString()
        var exponent = raw.length - 1
        var mantissa = BigDecimal(number)
            .movePointLeft(exponent)
            .setScale(3, RoundingMode.HALF_UP)

        if (mantissa >= BigDecimal.TEN) {
            mantissa = BigDecimal.ONE.setScale(3, RoundingMode.HALF_UP)
            exponent += 1
        }
        return "${mantissa.toPlainString()}e+$exponent"
    }

    companion object {
        private val MINUTE_SECONDS: BigInteger = BigInteger.valueOf(60L)
        private val HOUR_SECONDS: BigInteger = MINUTE_SECONDS.multiply(BigInteger.valueOf(60L))
        private val DAY_SECONDS: BigInteger = HOUR_SECONDS.multiply(BigInteger.valueOf(24L))
        private val YEAR_SECONDS: BigInteger = DAY_SECONDS.multiply(BigInteger.valueOf(365L))
        private val BILLION_YEARS: BigInteger = BigInteger.valueOf(1_000_000_000L)
    }
}
