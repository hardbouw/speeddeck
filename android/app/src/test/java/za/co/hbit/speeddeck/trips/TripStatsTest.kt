package za.co.hbit.speeddeck.trips

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val METRES_PER_DEGREE = 111_195.08

/** A point [north] metres up from a base position, one per second unless told otherwise. */
fun point(second: Int, north: Double, speedMps: Float = 20f, accuracy: Float? = 5f, east: Double = 0.0) = TripPoint(
    timeMillis = 1_796_800_000_000L + second * 1000L,
    elapsedMillis = 50_000L + second * 1000L,
    latitude = -26.0 + north / METRES_PER_DEGREE,
    longitude = 28.0 + east / (METRES_PER_DEGREE * cos(Math.toRadians(-26.0))),
    speedMps = speedMps,
    accuracyM = accuracy,
    altitudeM = 1500.0,
)

class TripStatsTest {
    private fun straightLine() = (0..100).map { point(it, it * 20.0) }

    @Test fun straightLineOfKnownLength() {
        val s = TripAccumulator.summarise(straightLine(), 2.0)
        assertEquals(2000.0, s.distanceM, 2.0)
        assertEquals(100_000, s.movingMillis)
        assertEquals(20.0, s.averageMovingMps, 0.05)
        assertEquals(20f, s.maxSpeedMps)
        assertEquals(101, s.pointCount)
    }

    @Test fun stationaryJitterGivesZeroDistance() {
        val cloud = (0..600).map {
            point(it, sin(it * 1.7) * 8, speedMps = 0.4f, east = cos(it * 2.3) * 8)
        }
        val s = TripAccumulator.summarise(cloud, 2.0)
        assertEquals(0.0, s.distanceM, 0.0)
        assertEquals(0, s.movingMillis)
        assertEquals(0f, s.maxSpeedMps)
    }

    @Test fun badAccuracyPointIsIgnored() {
        val points = straightLine().toMutableList()
        points[50] = point(50, 1000.0, speedMps = 60f, accuracy = 80f, east = 200.0)
        val s = TripAccumulator.summarise(points, 2.0)
        assertEquals(2000.0, s.distanceM, 2.0)
        assertEquals(20f, s.maxSpeedMps)
        assertEquals(100_000, s.movingMillis)
    }

    @Test fun teleportJumpIsIgnored() {
        val points = straightLine().toMutableList()
        points[40] = point(40, 800.0, east = 5000.0)
        val acc = TripAccumulator(2.0)
        val verdicts = points.map { acc.add(it) }
        assertEquals(PointVerdict.JUMP, verdicts[40])
        assertEquals(2000.0, acc.summary.distanceM, 2.0)
    }

    @Test fun recoversWhenTheFirstPointWasTheBadOne() {
        val points = listOf(point(0, 0.0, east = 90_000.0)) + (1..100).map { point(it, it * 20.0) }
        val s = TripAccumulator.summarise(points, 2.0)
        assertTrue("distance ${s.distanceM}", s.distanceM in 1900.0..2000.0)
    }

    @Test fun tunnelGapIsBridged() {
        val points = straightLine().filterIndexed { i, _ -> i !in 31..69 }
        val s = TripAccumulator.summarise(points, 2.0)
        assertEquals(2000.0, s.distanceM, 2.0)
        assertEquals(100_000, s.movingMillis)
    }

    @Test fun aStopAddsNeitherDistanceNorMovingTime() {
        val points = (0..10).map { point(it, it * 20.0) } +
            (11..70).map { point(it, 200.0 + (it % 3), speedMps = 0f) } +
            (71..80).map { point(it, 200.0 + (it - 70) * 20.0) }
        val s = TripAccumulator.summarise(points, 2.0)
        assertEquals(400.0, s.distanceM, 1.0)
        assertEquals(20_000, s.movingMillis)
    }

    @Test fun anUnobservedStopDoesNotCountAsMoving() {
        val points = (0..10).map { point(it, it * 20.0) } + point(610, 205.0) + point(611, 225.0)
        val s = TripAccumulator.summarise(points, 2.0)
        assertEquals(11_000, s.movingMillis)
    }

    @Test fun downsampleKeepsTheExtremes() {
        val samples = (0 until 10_000).map { ChartSample(it * 1000L, if (it == 4321) 90f else (it % 30).toFloat()) }
        val out = downsample(samples)
        assertTrue(out.size in 400..500)
        assertEquals(90f, out.maxOf { it.speedMps })
        assertEquals(0f, out.minOf { it.speedMps })
        assertEquals(out.sortedBy { it.elapsedMillis }, out)
    }
}
