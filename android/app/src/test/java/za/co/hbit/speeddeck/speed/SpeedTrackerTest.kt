package za.co.hbit.speeddeck.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SECOND = 1_000_000_000L

class SpeedTrackerTest {
    private val tracker = SpeedTracker()

    private fun fix(atSeconds: Double, kmh: Double): SpeedSnapshot {
        val t = (atSeconds * SECOND).toLong()
        tracker.onFix(t, (kmh / 3.6).toFloat(), 0.5f, t)
        return tracker.snapshot(t)
    }

    @Test fun belowZeroThresholdShowsZero() {
        assertEquals(0.0, fix(1.0, 1.9).kmh!!, 0.0)
        assertEquals(2.5, fix(2.0, 2.5).kmh!!, 0.01)
    }

    @Test fun thresholdIsConfigurable() {
        tracker.config = TrackerConfig(zeroThresholdKmh = 5.0)
        assertEquals(0.0, fix(1.0, 4.9).kmh!!, 0.0)
    }

    @Test fun zeroResetsTheSmoother() {
        fix(1.0, 80.0)
        fix(2.0, 0.0)
        assertEquals(30.0, fix(3.0, 30.0).kmh!!, 0.01)
    }

    @Test fun pullingAwayFromStandstillHasNoLag() {
        fix(1.0, 0.0)
        assertEquals(100.0, fix(2.0, 100.0).kmh!!, 0.01)
    }

    @Test fun stepSettlesWithinAboutASecond() {
        fix(1.0, 3.0)
        val first = fix(2.0, 100.0).kmh!!
        val oneSecondLater = fix(3.0, 100.0).kmh!!
        assertTrue("first $first", first > 55)
        assertTrue("after 1 s $oneSecondLater", oneSecondLater > 80)
        assertTrue(fix(4.0, 100.0).kmh!! > 92)
    }

    @Test fun rampLagIsUnderASecond() {
        var shown = 0.0
        for (s in 1..20) shown = fix(s.toDouble(), 10.0 + s * 5).kmh!!
        val lagSeconds = (10.0 + 20 * 5 - shown) / 5
        assertTrue("lag $lagSeconds s", lagSeconds < 1.0)
    }

    @Test fun fasterFixesDoNotChangeTheLag() {
        fix(1.0, 50.0)
        fix(1.5, 100.0)
        val halves = fix(2.0, 100.0).kmh!!
        val other = SpeedTracker()
        other.onFix(SECOND, 50f / 3.6f, null, SECOND)
        other.onFix(2 * SECOND, 100f / 3.6f, null, 2 * SECOND)
        assertEquals(other.snapshot(2 * SECOND).kmh!!, halves, 0.01)
    }

    @Test fun waitingBeforeTheFirstFix() {
        val s = tracker.snapshot(100 * SECOND)
        assertEquals(Freshness.WAITING, s.freshness)
        assertNull(s.kmh)
    }

    @Test fun staleThenNoFix() {
        fix(10.0, 90.0)
        assertEquals(Freshness.LIVE, tracker.snapshot((12.5 * SECOND).toLong()).freshness)
        val stale = tracker.snapshot((12.6 * SECOND).toLong())
        assertEquals(Freshness.STALE, stale.freshness)
        assertEquals(90.0, stale.kmh!!, 0.01)
        assertEquals(Freshness.STALE, tracker.snapshot(15 * SECOND).freshness)
        val gone = tracker.snapshot((15.1 * SECOND).toLong())
        assertEquals(Freshness.NO_FIX, gone.freshness)
        assertNull(gone.kmh)
    }

    @Test fun recoversAfterNoFixWithoutOldSmoothing() {
        fix(1.0, 120.0)
        tracker.snapshot(20 * SECOND)
        assertEquals(40.0, fix(21.0, 40.0).kmh!!, 0.01)
    }

    @Test fun oldCachedFixIsIgnored() {
        tracker.onFix(SECOND, 30f, null, 60 * SECOND)
        assertEquals(Freshness.WAITING, tracker.snapshot(60 * SECOND).freshness)
    }

    @Test fun gpsStates() {
        assertEquals(GpsState.NO_PERMISSION, gpsState(false, false, true, Freshness.LIVE))
        assertEquals(GpsState.APPROXIMATE_ONLY, gpsState(false, true, true, Freshness.LIVE))
        assertEquals(GpsState.LOCATION_OFF, gpsState(true, true, false, Freshness.LIVE))
        assertEquals(GpsState.WAITING, gpsState(true, true, true, Freshness.WAITING))
        assertEquals(GpsState.NO_FIX, gpsState(true, true, true, Freshness.NO_FIX))
    }
}
