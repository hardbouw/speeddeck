package za.co.hbit.speeddeck.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import androidx.core.location.GnssStatusCompat
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import za.co.hbit.speeddeck.location.Fix
import za.co.hbit.speeddeck.location.FusedLocationSource
import za.co.hbit.speeddeck.location.GpsLocationSource
import za.co.hbit.speeddeck.location.LocationSource
import za.co.hbit.speeddeck.settings.Settings
import za.co.hbit.speeddeck.settings.SettingsRepository
import za.co.hbit.speeddeck.speed.BeepSchedule
import za.co.hbit.speeddeck.speed.GpsState
import za.co.hbit.speeddeck.speed.SpeedSnapshot
import za.co.hbit.speeddeck.speed.SpeedTracker
import za.co.hbit.speeddeck.speed.gpsState

data class LiveSpeed(
    val state: GpsState = GpsState.WAITING,
    val speed: SpeedSnapshot = SpeedSnapshot(),
    /** Satellites used in the fix, when the phone reports them. */
    val satellites: Int? = null,
)

/**
 * The one place location updates run. The visible screen and the trip service each hold it
 * while they need it, so there is one GPS request and one warning beep however many listen.
 * Main thread only.
 */
class SpeedEngine(context: Context, settingsRepository: SettingsRepository) {
    private val context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val locationManager = ContextCompat.getSystemService(this.context, LocationManager::class.java)!!
    /**
     * The GPS chip itself by default: on the test emulator Fused location skipped about one fix in
     * six, came at uneven intervals and changed the speed (68–89 km/h for a steady 80), while the
     * GPS provider passed every speed through unchanged. Fused only for a phone with no GPS.
     */
    private val source: LocationSource = when {
        LocationManager.GPS_PROVIDER in locationManager.allProviders -> GpsLocationSource(this.context)
        GoogleApiAvailabilityLight.getInstance().isGooglePlayServicesAvailable(this.context) == ConnectionResult.SUCCESS ->
            FusedLocationSource(this.context)
        else -> GpsLocationSource(this.context)
    }

    private val tracker = SpeedTracker()
    private val beeper = Beeper(this.context)
    private val beeps = BeepSchedule()
    private val holders = mutableSetOf<String>()
    private var running: Job? = null
    private var satellites: Int? = null
    private var satellitesAt = 0L

    private val _live = MutableStateFlow(LiveSpeed())
    val live: StateFlow<LiveSpeed> = _live.asStateFlow()

    private val _fixes = MutableSharedFlow<Fix>(extraBufferCapacity = 64)
    val fixes: SharedFlow<Fix> = _fixes.asSharedFlow()

    init {
        scope.launch {
            settingsRepository.settings.collect { s: Settings -> tracker.config = s.tracker }
        }
        ContextCompat.registerReceiver(
            this.context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = refresh()
            },
            IntentFilter(LocationManager.MODE_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    fun acquire(holder: String) {
        holders.add(holder)
        refresh()
    }

    fun release(holder: String) {
        holders.remove(holder)
        refresh()
    }

    /** Re-check permission and the location switch, and start or stop updates to match. */
    fun refresh() {
        val wanted = holders.isNotEmpty() && fineGranted() && LocationManagerCompat.isLocationEnabled(locationManager)
        if (wanted && running == null) start()
        if (!wanted && running != null) stop()
        publish()
    }

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun fineGranted() = granted(Manifest.permission.ACCESS_FINE_LOCATION)

    private val gnss = object : GnssStatusCompat.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatusCompat) {
            satellites = (0 until status.satelliteCount).count { status.usedInFix(it) }
            satellitesAt = SystemClock.elapsedRealtime()
        }
    }

    @SuppressLint("MissingPermission")
    private fun start() {
        running = scope.launch {
            launch {
                // Updates only end on an error; try again rather than sit at "No fix" for a whole trip.
                while (isActive) {
                    source.fixes()
                        .catch { Log.w("SpeedDeck", "Location updates failed", it) }
                        .collect { fix ->
                            tracker.onFix(fix.elapsedNanos, fix.speedMps, fix.speedAccuracyMps, SystemClock.elapsedRealtimeNanos())
                            _fixes.tryEmit(fix)
                            publish()
                        }
                    delay(RETRY_MILLIS)
                }
            }
            // Fix age, the stale and no-fix states and the repeat beep need a clock of their own.
            while (isActive) {
                delay(250)
                publish()
            }
        }
        runCatching {
            LocationManagerCompat.registerGnssStatusCallback(locationManager, gnss, Handler(Looper.getMainLooper()))
        }.onFailure { Log.w("SpeedDeck", "No satellite status", it) }
    }

    private fun stop() {
        running?.cancel()
        running = null
        runCatching { LocationManagerCompat.unregisterGnssStatusCallback(locationManager, gnss) }
        satellites = null
        tracker.reset()
        beeps.due(false, 0)
    }

    private fun publish() {
        val speed = tracker.snapshot(SystemClock.elapsedRealtimeNanos())
        if (running != null && beeps.due(speed.overSpeed, SystemClock.elapsedRealtime())) beeper.beep()
        val state = gpsState(
            fineGranted = fineGranted(),
            coarseGranted = granted(Manifest.permission.ACCESS_COARSE_LOCATION),
            locationOn = LocationManagerCompat.isLocationEnabled(locationManager),
            freshness = speed.freshness,
        )
        val fresh = SystemClock.elapsedRealtime() - satellitesAt < 5_000
        _live.update { LiveSpeed(state, speed, satellites.takeIf { fresh }) }
    }

    private companion object {
        const val RETRY_MILLIS = 5_000L
    }
}
