package za.co.hbit.speeddeck.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverSpeedTest {
    private val monitor = OverSpeedMonitor()

    private fun feed(vararg kmh: Double): List<Boolean> =
        kmh.map { monitor.onFix(it, 120.0, true); monitor.active }

    @Test fun needsTwoConsecutiveFixes() {
        assertEquals(listOf(false, false, false, true), feed(121.0, 119.0, 122.0, 123.0))
    }

    @Test fun noFlickerHoveringAtTheLimit() {
        feed(121.0, 121.0)
        val hovering = feed(119.5, 120.5, 118.0, 117.0, 121.0, 119.0)
        assertTrue(hovering.all { it })
        assertFalse(feed(116.9).single())
        // Hovering again after it went off needs two fixes above once more.
        assertEquals(listOf(false, false, false), feed(120.5, 119.9, 120.5))
    }

    @Test fun disabledIsNeverActive() {
        monitor.onFix(200.0, 120.0, false)
        monitor.onFix(200.0, 120.0, false)
        assertFalse(monitor.active)
    }

    @Test fun beepAtStartThenEveryTenSeconds() {
        val beeps = BeepSchedule()
        val at = (0L..25_000L step 250).filter { beeps.due(true, it) }
        assertEquals(listOf(0L, 10_000L, 20_000L), at)
        assertFalse(beeps.due(false, 25_500))
        assertTrue(beeps.due(true, 26_000))
    }

    @Test fun trackerReportsOverSpeed() {
        val tracker = SpeedTracker(TrackerConfig(limitKmh = 100.0, warningEnabled = true))
        val second = 1_000_000_000L
        tracker.onFix(second, 110f / 3.6f, null, second)
        assertFalse(tracker.snapshot(second).overSpeed)
        tracker.onFix(2 * second, 110f / 3.6f, null, 2 * second)
        assertTrue(tracker.snapshot(2 * second).overSpeed)
        // Lost signal stops the warning.
        assertFalse(tracker.snapshot(10 * second).overSpeed)
    }
}
