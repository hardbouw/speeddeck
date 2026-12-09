package za.co.hbit.speeddeck.trips

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class TripPoint(
    /** UTC epoch milliseconds. */
    val timeMillis: Long,
    /** Monotonic milliseconds, for durations between points. */
    val elapsedMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val speedMps: Float,
    val accuracyM: Float?,
    val altitudeM: Double?,
)

data class TripSummary(
    val distanceM: Double = 0.0,
    val movingMillis: Long = 0,
    val maxSpeedMps: Float = 0f,
    val pointCount: Int = 0,
) {
    val averageMovingMps: Double
        get() = if (movingMillis > 0) distanceM / (movingMillis / 1000.0) else 0.0
}

enum class PointVerdict { ACCEPTED, BAD_ACCURACY, STATIONARY, JUMP }

fun distanceMetres(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val radius = 6_371_008.8
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * radius * asin(min(1.0, sqrt(a)))
}

/**
 * Adds up a trip point by point. Distance is the sum between consecutive accepted points:
 * accuracy of 30 m or better, speed at or above the zero threshold (so standing still adds
 * nothing) and no jump that would need more than 300 km/h.
 */
class TripAccumulator(private val zeroThresholdKmh: Double) {
    private var anchor: TripPoint? = null
    private var previousElapsed: Long? = null
    private var stoppedSinceAnchor = 0L
    private var jumpsInARow = 0

    var summary = TripSummary()
        private set

    fun add(point: TripPoint): PointVerdict {
        summary = summary.copy(pointCount = summary.pointCount + 1)
        val sincePrevious = previousElapsed?.let { point.elapsedMillis - it } ?: 0
        previousElapsed = point.elapsedMillis

        val stationary = point.speedMps * 3.6 < zeroThresholdKmh
        if (stationary) stoppedSinceAnchor += sincePrevious

        val accuracy = point.accuracyM
        if (accuracy == null || accuracy > MAX_ACCURACY_M) return PointVerdict.BAD_ACCURACY
        if (stationary) return PointVerdict.STATIONARY
        if (point.speedMps * 3.6 > MAX_KMH) return PointVerdict.JUMP

        val from = anchor
        if (from == null) {
            take(point, 0.0, 0)
            return PointVerdict.ACCEPTED
        }
        val millis = point.elapsedMillis - from.elapsedMillis
        val metres = distanceMetres(from.latitude, from.longitude, point.latitude, point.longitude)
        if (millis <= 0 || metres / (millis / 1000.0) * 3.6 > MAX_KMH) {
            // Several in a row mean the anchor itself was wrong: start again from here.
            if (++jumpsInARow >= REANCHOR_AFTER) take(point, 0.0, 0)
            return PointVerdict.JUMP
        }
        var moving = (millis - stoppedSinceAnchor).coerceAtLeast(0)
        // A long hole in which the car barely moved was a stop that was not observed.
        if (moving > GAP_MILLIS && metres / (moving / 1000.0) * 3.6 < zeroThresholdKmh) moving = 0
        take(point, metres, moving)
        return PointVerdict.ACCEPTED
    }

    private fun take(point: TripPoint, metres: Double, movingMillis: Long) {
        anchor = point
        stoppedSinceAnchor = 0
        jumpsInARow = 0
        summary = summary.copy(
            distanceM = summary.distanceM + metres,
            movingMillis = summary.movingMillis + movingMillis,
            maxSpeedMps = maxOf(summary.maxSpeedMps, point.speedMps),
        )
    }

    companion object {
        const val MAX_ACCURACY_M = 30f
        const val MAX_KMH = 300.0
        private const val GAP_MILLIS = 10_000L
        private const val REANCHOR_AFTER = 3

        fun summarise(points: List<TripPoint>, zeroThresholdKmh: Double): TripSummary =
            TripAccumulator(zeroThresholdKmh).also { acc -> points.forEach { acc.add(it) } }.summary
    }
}
