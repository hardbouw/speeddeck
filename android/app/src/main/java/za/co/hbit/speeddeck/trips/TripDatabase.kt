package za.co.hbit.speeddeck.trips

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

enum class TripStatus { RECORDING, COMPLETE, INTERRUPTED }

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startMillis: Long,
    val endMillis: Long? = null,
    val status: TripStatus = TripStatus.RECORDING,
    /** The threshold in force for this trip, so its figures can be worked out again. */
    val zeroThresholdKmh: Double,
    val distanceM: Double = 0.0,
    val movingMillis: Long = 0,
    val maxSpeedMps: Float = 0f,
    val pointCount: Int = 0,
) {
    val durationMillis: Long get() = ((endMillis ?: startMillis) - startMillis).coerceAtLeast(0)
    val averageMovingMps: Double get() = TripSummary(distanceM, movingMillis).averageMovingMps

    fun with(summary: TripSummary) = copy(
        distanceM = summary.distanceM,
        movingMillis = summary.movingMillis,
        maxSpeedMps = summary.maxSpeedMps,
        pointCount = summary.pointCount,
    )
}

@Entity(
    tableName = "points",
    foreignKeys = [ForeignKey(TripEntity::class, ["id"], ["tripId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("tripId")],
)
data class PointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val timeMillis: Long,
    val elapsedMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val speedMps: Float,
    val accuracyM: Float?,
    val altitudeM: Double?,
) {
    fun toPoint() = TripPoint(timeMillis, elapsedMillis, latitude, longitude, speedMps, accuracyM, altitudeM)
}

@Dao
interface TripDao {
    @Insert suspend fun insert(trip: TripEntity): Long

    @Update suspend fun update(trip: TripEntity)

    @Insert suspend fun insertPoints(points: List<PointEntity>)

    @Query("SELECT * FROM trips ORDER BY startMillis DESC")
    fun trips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun trip(id: Long): TripEntity?

    @Query("SELECT * FROM trips WHERE status = 'RECORDING'")
    suspend fun openTrips(): List<TripEntity>

    @Query("SELECT * FROM points WHERE tripId = :tripId ORDER BY elapsedMillis, id")
    suspend fun points(tripId: Long): List<PointEntity>

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [TripEntity::class, PointEntity::class], version = 1)
abstract class TripDatabase : RoomDatabase() {
    abstract fun dao(): TripDao

    companion object {
        fun open(context: Context): TripDatabase =
            Room.databaseBuilder(context.applicationContext, TripDatabase::class.java, "trips.db").build()
    }
}
