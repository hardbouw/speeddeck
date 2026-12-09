package za.co.hbit.speeddeck.ui

import android.content.Context
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import za.co.hbit.speeddeck.R
import za.co.hbit.speeddeck.speed.SpeedUnit

/** South African formats in whichever of the two languages the app is showing. */
class Formats(private val context: Context) {
    val locale: Locale = Locale.forLanguageTag(
        if (context.resources.configuration.locales[0].language == "af") "af-ZA" else "en-ZA",
    )

    fun unit(unit: SpeedUnit): String = context.getString(
        when (unit) {
            SpeedUnit.KMH -> R.string.unit_kmh
            SpeedUnit.MPH -> R.string.unit_mph
            SpeedUnit.KNOTS -> R.string.unit_knots
        },
    )

    private fun distanceUnit(unit: SpeedUnit): String = context.getString(
        when (unit) {
            SpeedUnit.KMH -> R.string.unit_km
            SpeedUnit.MPH -> R.string.unit_mi
            SpeedUnit.KNOTS -> R.string.unit_nmi
        },
    )

    fun distance(metres: Double, unit: SpeedUnit): String {
        val value = unit.distance(metres)
        val pattern = if (value < 10) "%.2f %s" else "%.1f %s"
        return String.format(locale, pattern, value, distanceUnit(unit))
    }

    fun speed(mps: Double, unit: SpeedUnit): String = "${unit.speed(mps).roundToInt()} ${unit(unit)}"

    private fun at(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())

    fun date(millis: Long): String = DateTimeFormatter.ofPattern("dd MMM yyyy", locale).format(at(millis))

    fun time(millis: Long): String = DateTimeFormatter.ofPattern("HH:mm", locale).format(at(millis))

    fun dateTime(millis: Long): String = "${date(millis)} ${time(millis)}"

    /** m:ss, or h:mm:ss from an hour up. */
    fun duration(millis: Long): String {
        val total = millis / 1000
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val seconds = total % 60
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
        }
    }
}
