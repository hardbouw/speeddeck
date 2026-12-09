package za.co.hbit.speeddeck.export

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import za.co.hbit.speeddeck.trips.TripPoint

/** Every recorded point, as recorded. Numbers use Locale.ROOT. */
object Csv {
    private val timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxxx", Locale.ROOT)

    fun write(out: Appendable, points: List<TripPoint>, zone: ZoneId) {
        out.append("time,lat,lon,speed_kmh,accuracy_m,altitude_m\r\n")
        for (p in points) {
            out.append(OffsetDateTime.ofInstant(Instant.ofEpochMilli(p.timeMillis), zone).format(timeFormat))
            out.append(String.format(Locale.ROOT, ",%.7f,%.7f,%.1f,", p.latitude, p.longitude, p.speedMps * 3.6))
            p.accuracyM?.let { out.append(String.format(Locale.ROOT, "%.1f", it)) }
            out.append(',')
            p.altitudeM?.let { out.append(String.format(Locale.ROOT, "%.1f", it)) }
            out.append("\r\n")
        }
    }
}
