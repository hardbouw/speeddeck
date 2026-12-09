package za.co.hbit.speeddeck.trips

import kotlinx.coroutines.flow.Flow

class TripRepository(private val dao: TripDao) {
    val trips: Flow<List<TripEntity>> = dao.trips()

    suspend fun trip(id: Long) = dao.trip(id)

    suspend fun points(tripId: Long): List<TripPoint> = dao.points(tripId).map { it.toPoint() }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun create(startMillis: Long, zeroThresholdKmh: Double): TripEntity {
        val trip = TripEntity(startMillis = startMillis, zeroThresholdKmh = zeroThresholdKmh)
        return trip.copy(id = dao.insert(trip))
    }

    /** Write a batch of points and the running totals. */
    suspend fun save(trip: TripEntity, batch: List<TripPoint>, summary: TripSummary) {
        if (batch.isNotEmpty()) {
            dao.insertPoints(
                batch.map {
                    PointEntity(
                        tripId = trip.id, timeMillis = it.timeMillis, elapsedMillis = it.elapsedMillis,
                        latitude = it.latitude, longitude = it.longitude, speedMps = it.speedMps,
                        accuracyM = it.accuracyM, altitudeM = it.altitudeM,
                    )
                },
            )
        }
        dao.update(trip.with(summary))
    }

    /** Work the figures out from the stored points and give the trip an end. */
    suspend fun close(trip: TripEntity, status: TripStatus, endMillis: Long? = null) {
        val points = points(trip.id)
        dao.update(
            trip.with(TripAccumulator.summarise(points, trip.zeroThresholdKmh)).copy(
                status = status,
                // An interrupted trip ends at its last point; one with none ends where it began.
                endMillis = endMillis ?: points.lastOrNull()?.timeMillis?.coerceAtLeast(trip.startMillis) ?: trip.startMillis,
            ),
        )
    }

    /** Close trips that have no end although nothing is recording them. */
    suspend fun closeAbandoned() {
        dao.openTrips().forEach { close(it, TripStatus.INTERRUPTED) }
    }
}
