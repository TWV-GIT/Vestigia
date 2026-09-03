package be.wolf.metalfinds.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object GpsFormatPolicy {
    fun roundCoordinate(value: Double): Double =
        BigDecimal.valueOf(value).setScale(7, RoundingMode.HALF_UP).toDouble()

    fun formatCoordinate(value: Double?): String {
        if (value == null) return "-"
        val rounded = BigDecimal.valueOf(value).setScale(7, RoundingMode.HALF_UP)
        return rounded.stripTrailingZeros().toPlainString()
    }

    fun formatCoordinateOrEmpty(value: Double?): String =
        if (value == null) "" else formatCoordinate(value)

    fun formatAccuracyMeters(value: Float?): String {
        if (value == null) return "0.0"
        val symbols = DecimalFormatSymbols(Locale.US)
        return DecimalFormat("0.0", symbols).format(value)
    }
}
