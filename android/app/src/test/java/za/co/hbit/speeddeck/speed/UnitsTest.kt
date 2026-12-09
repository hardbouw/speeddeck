package za.co.hbit.speeddeck.speed

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitsTest {
    @Test fun speeds() {
        assertEquals(36.0, SpeedUnit.KMH.speed(10.0), 1e-9)
        assertEquals(22.3694, SpeedUnit.MPH.speed(10.0), 1e-9)
        assertEquals(19.4384, SpeedUnit.KNOTS.speed(10.0), 1e-9)
    }

    @Test fun distancesFollowTheUnit() {
        assertEquals(1.0, SpeedUnit.KMH.distance(1000.0), 1e-9)
        assertEquals(1.0, SpeedUnit.MPH.distance(1609.344), 1e-9)
        assertEquals(1.0, SpeedUnit.KNOTS.distance(1852.0), 1e-9)
    }

    @Test fun kmhRoundTrip() {
        for (unit in SpeedUnit.entries) {
            assertEquals(120.0, unit.toKmh(unit.fromKmh(120.0)), 1e-9)
        }
        assertEquals(74.565, SpeedUnit.MPH.fromKmh(120.0), 0.01)
    }
}
