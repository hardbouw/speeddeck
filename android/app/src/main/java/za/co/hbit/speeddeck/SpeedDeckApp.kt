package za.co.hbit.speeddeck

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import za.co.hbit.speeddeck.service.SpeedEngine
import za.co.hbit.speeddeck.settings.SettingsRepository
import za.co.hbit.speeddeck.trips.TripDatabase
import za.co.hbit.speeddeck.trips.TripRepository

class SpeedDeckApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val settings by lazy { SettingsRepository(this) }
    val trips by lazy { TripRepository(TripDatabase.open(this).dao()) }
    val engine by lazy { SpeedEngine(this, settings) }

    /** Finishes before any new trip starts, so a new trip is never mistaken for an old one. */
    lateinit var recovery: Job
        private set

    override fun onCreate() {
        super.onCreate()
        // A new process has no running service: any open trip was cut off.
        recovery = scope.launch { trips.closeAbandoned() }
    }
}
