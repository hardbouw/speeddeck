package za.co.hbit.speeddeck.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** The plain GPS provider, used on phones without Google Play services. */
class GpsLocationSource(context: Context) : LocationSource {
    private val context = context.applicationContext

    @SuppressLint("MissingPermission") // The engine only collects with the permission granted.
    override fun fixes(): Flow<Fix> = callbackFlow {
        val manager = ContextCompat.getSystemService(context, LocationManager::class.java)
            ?: error("No location service")
        val listener = LocationListenerCompat { location -> location.toFix()?.let { trySend(it) } }
        val request = LocationRequestCompat.Builder(1000L)
            .setMinUpdateIntervalMillis(500L)
            .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
            .build()
        LocationManagerCompat.requestLocationUpdates(
            manager, LocationManager.GPS_PROVIDER, request, listener, Looper.getMainLooper(),
        )
        awaitClose { LocationManagerCompat.removeUpdates(manager, listener) }
    }
}
