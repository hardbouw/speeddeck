package za.co.hbit.speeddeck.location

import kotlinx.coroutines.flow.Flow

/** One GPS fix that carries a measured speed. Speed is never derived from positions. */
data class Fix(
    /** Monotonic time of the fix; used for its age and for time between points. */
    val elapsedNanos: Long,
    /** UTC time of the fix in epoch milliseconds, for trip files. */
    val timeMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val speedMps: Float,
    val speedAccuracyMps: Float?,
    val accuracyM: Float?,
    val altitudeM: Double?,
)

interface LocationSource {
    /** Fixes while collected; collecting starts the updates and cancelling stops them. */
    fun fixes(): Flow<Fix>
}
