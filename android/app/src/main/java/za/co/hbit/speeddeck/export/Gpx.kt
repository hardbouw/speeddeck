package za.co.hbit.speeddeck.export

import java.time.Instant
import java.util.Locale
import za.co.hbit.speeddeck.trips.PointVerdict
import za.co.hbit.speeddeck.trips.TripAccumulator
import za.co.hbit.speeddeck.trips.TripPoint

/** GPX 1.1. All numbers use Locale.ROOT: a decimal comma would corrupt the file. */
object Gpx {
    private const val SEGMENT_GAP_MILLIS = 10_000L

    /** Points fit for a map: bad-accuracy points and impossible jumps are left out. */
    fun plausible(points: List<TripPoint>): List<TripPoint> {
        val check = TripAccumulator(zeroThresholdKmh = 0.0)
        return points.filter { check.add(it) == PointVerdict.ACCEPTED }
    }

    fun write(out: Appendable, name: String, points: List<TripPoint>) {
        val kept = plausible(points)
        out.append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        out.append(
            """<gpx version="1.1" creator="SpeedDeck" xmlns="http://www.topografix.com/GPX/1/1" """ +
                """xmlns:gpxtpx="http://www.garmin.com/xmlschemas/TrackPointExtension/v2">""",
        ).append('\n')
        out.append("<trk>\n<name>").append(escape(name)).append("</name>\n")
        var previous: Long? = null
        for (p in kept) {
            val gap = previous?.let { p.elapsedMillis - it > SEGMENT_GAP_MILLIS } ?: false
            if (previous == null) out.append("<trkseg>\n")
            if (gap) out.append("</trkseg>\n<trkseg>\n")
            previous = p.elapsedMillis
            out.append(String.format(Locale.ROOT, "<trkpt lat=\"%.7f\" lon=\"%.7f\">", p.latitude, p.longitude))
            p.altitudeM?.let { out.append(String.format(Locale.ROOT, "<ele>%.1f</ele>", it)) }
            out.append("<time>").append(Instant.ofEpochMilli(p.timeMillis).toString()).append("</time>")
            out.append("<extensions><gpxtpx:TrackPointExtension>")
            out.append(String.format(Locale.ROOT, "<gpxtpx:speed>%.2f</gpxtpx:speed>", p.speedMps))
            out.append("</gpxtpx:TrackPointExtension></extensions></trkpt>\n")
        }
        if (previous != null) out.append("</trkseg>\n")
        out.append("</trk>\n</gpx>\n")
    }

    private fun escape(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
