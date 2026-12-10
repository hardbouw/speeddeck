package za.co.hbit.speeddeck.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import za.co.hbit.speeddeck.SpeedDeckApp
import za.co.hbit.speeddeck.export.Csv
import za.co.hbit.speeddeck.export.Gpx
import za.co.hbit.speeddeck.service.TripService
import za.co.hbit.speeddeck.settings.Settings
import za.co.hbit.speeddeck.trips.TripEntity

sealed interface Modal {
    data object Settings : Modal
    data object Trips : Modal
    data class Trip(val id: Long) : Modal
    data object About : Modal
}

enum class ExportKind(val extension: String, val mime: String) {
    GPX("gpx", "application/gpx+xml"),
    CSV("csv", "text/csv"),
}

class MainViewModel(application: Application, private val saved: SavedStateHandle) : AndroidViewModel(application) {
    private val app = application as SpeedDeckApp

    val engine = app.engine
    val recording = TripService.recording
    val settings = app.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val trips = app.trips.trips.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Open modals, the top one last. */
    val modals = mutableStateListOf<Modal>()
    var hud by mutableStateOf(false)

    /** Chosen by dragging on the digits; null means the system's own brightness. */
    var brightness by mutableStateOf<Float?>(null)
    var explainNotification by mutableStateOf(false)

    /** The trip a "Save" file picker is open for; kept if Android recreates the app meanwhile. */
    var pendingExport: Pair<Long, ExportKind>?
        get() {
            val id = saved.get<Long>("export_trip") ?: return null
            val kind = saved.get<String>("export_kind")?.let { k -> ExportKind.entries.find { it.name == k } } ?: return null
            return id to kind
        }
        set(value) {
            saved["export_trip"] = value?.first
            saved["export_kind"] = value?.second?.name
        }

    init {
        viewModelScope.launch {
            val granted = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            if (app.settings.settings.first().startInHud && granted) hud = true
        }
    }

    fun open(modal: Modal) {
        if (modals.lastOrNull() != modal) modals.add(modal)
    }

    fun closeTop() {
        if (modals.isNotEmpty()) modals.removeAt(modals.lastIndex)
    }

    fun update(change: (Settings) -> Settings) {
        viewModelScope.launch { app.settings.update(change) }
    }

    suspend fun trip(id: Long): TripEntity? = app.trips.trip(id)

    suspend fun points(id: Long) = app.trips.points(id)

    fun delete(id: Long) {
        closeTop()
        app.scope.launch { app.trips.delete(id) }
    }

    fun fileName(trip: TripEntity, kind: ExportKind): String {
        val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HHmm", Locale.ROOT)
            .format(Instant.ofEpochMilli(trip.startMillis).atZone(ZoneId.systemDefault()))
        return "SpeedDeck $stamp.${kind.extension}"
    }

    private suspend fun content(trip: TripEntity, kind: ExportKind): String {
        val points = app.trips.points(trip.id)
        return withContext(Dispatchers.Default) {
            buildString {
                when (kind) {
                    ExportKind.GPX -> Gpx.write(this, fileName(trip, kind).removeSuffix(".gpx"), points)
                    ExportKind.CSV -> Csv.write(this, points, ZoneId.systemDefault())
                }
            }
        }
    }

    /** Write the export to the document the user picked. */
    fun save(uri: Uri, tripId: Long, kind: ExportKind, done: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                val trip = app.trips.trip(tripId)!!
                val text = content(trip, kind)
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
                }
            }.isSuccess
            done(ok)
        }
    }

    /** Write the export to the cache and hand back a link other apps may read. */
    fun share(trip: TripEntity, kind: ExportKind, done: (Uri?) -> Unit) {
        viewModelScope.launch {
            val uri = runCatching {
                val text = content(trip, kind)
                val file = withContext(Dispatchers.IO) {
                    val folder = File(app.cacheDir, "exports").apply { mkdirs() }
                    File(folder, fileName(trip, kind)).apply { writeText(text) }
                }
                FileProvider.getUriForFile(app, "${app.packageName}.files", file)
            }.getOrNull()
            done(uri)
        }
    }
}
