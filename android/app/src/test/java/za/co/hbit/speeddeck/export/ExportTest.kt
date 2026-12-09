package za.co.hbit.speeddeck.export

import java.io.ByteArrayInputStream
import java.time.ZoneId
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import za.co.hbit.speeddeck.trips.point

class ExportTest {
    private val original = Locale.getDefault()

    @After fun restore() = Locale.setDefault(original)

    private val points = (0..5).map { point(it, it * 20.0) } + point(30, 700.0) + point(31, 720.0, accuracy = 90f)

    private fun forEachSouthAfricanLocale(check: () -> Unit) {
        for (locale in listOf(Locale("en", "ZA"), Locale("af", "ZA"))) {
            Locale.setDefault(locale)
            // These locales write a decimal comma, which is what the exporters must not do.
            assertEquals("1,5", String.format("%.1f", 1.5))
            check()
        }
    }

    @Test fun gpxIsValidWithUtcTimesAndDecimalPoints() = forEachSouthAfricanLocale {
        val gpx = StringBuilder().also { Gpx.write(it, "Trip <1> & more", points) }.toString()
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(ByteArrayInputStream(gpx.toByteArray()))
        assertEquals("gpx", doc.documentElement.localName)
        assertEquals("1.1", doc.documentElement.getAttribute("version"))
        // One break for the 25 s gap; the bad-accuracy point is left out.
        assertEquals(2, doc.getElementsByTagName("trkseg").length)
        val trackPoints = doc.getElementsByTagName("trkpt")
        assertEquals(7, trackPoints.length)
        val first = trackPoints.item(0) as Element
        assertTrue(first.getAttribute("lat").matches(Regex("-?\\d+\\.\\d{7}")))
        assertTrue(first.getAttribute("lon").matches(Regex("-?\\d+\\.\\d{7}")))
        assertEquals("1500.0", first.getElementsByTagName("ele").item(0).textContent)
        assertTrue(first.getElementsByTagName("time").item(0).textContent.matches(Regex("\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d:\\d\\dZ")))
        assertEquals("20.00", first.getElementsByTagName("gpxtpx:speed").item(0).textContent)
        assertEquals("Trip <1> & more", doc.getElementsByTagName("name").item(0).textContent)
    }

    @Test fun emptyTripStillGivesValidGpx() {
        val gpx = StringBuilder().also { Gpx.write(it, "Empty", emptyList()) }.toString()
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(gpx.toByteArray()))
    }

    @Test fun csvHasOffsetTimesAndDecimalPoints() = forEachSouthAfricanLocale {
        val csv = StringBuilder().also { Csv.write(it, points, ZoneId.of("Africa/Johannesburg")) }.toString()
        val lines = csv.trim().split("\r\n")
        assertEquals("time,lat,lon,speed_kmh,accuracy_m,altitude_m", lines[0])
        assertEquals(points.size + 1, lines.size)
        for (line in lines.drop(1)) {
            val cells = line.split(",")
            assertEquals(line, 6, cells.size)
            assertTrue(cells[0], cells[0].endsWith("+02:00"))
        }
        assertEquals("72.0", lines[1].split(",")[3])
        assertEquals("5.0", lines[1].split(",")[4])
    }
}
