package za.co.hbit.speeddeck.location

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import za.co.hbit.speeddeck.speed.SpeedTracker
import za.co.hbit.speeddeck.speed.TrackerConfig

class FakeDriveTest {
    @Test fun aScriptedDriveShowsSpeedAndWarnsOverTheLimit() = runBlocking {
        val kmh = listOf(0, 0, 40, 80, 121, 124, 124, 110, 0)
        val drive = kmh.mapIndexed { i, v ->
            val t = (i + 1) * 1_000_000_000L
            Fix(t, i * 1000L, -26.0, 28.0, v / 3.6f, null, 5f, null)
        }
        val shown = mutableListOf<Int>()
        val warned = mutableListOf<Boolean>()
        SpeedTracker(TrackerConfig(warningEnabled = true)).follow(FakeLocationSource(drive)) { _, s ->
            shown += Math.round(s.kmh!!).toInt()
            warned += s.overSpeed
        }
        assertEquals(listOf(0, 0, 40, 64, 98, 114, 120, 114, 0), shown)
        assertEquals(false, warned.last())
    }
}
