package za.co.hbit.speeddeck

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings as SystemSettings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import za.co.hbit.speeddeck.service.TripService
import za.co.hbit.speeddeck.speed.GpsState
import za.co.hbit.speeddeck.trips.TripEntity
import za.co.hbit.speeddeck.ui.AboutModal
import za.co.hbit.speeddeck.ui.ExportKind
import za.co.hbit.speeddeck.ui.HudScreen
import za.co.hbit.speeddeck.ui.MainViewModel
import za.co.hbit.speeddeck.ui.Modal
import za.co.hbit.speeddeck.ui.SettingsModal
import za.co.hbit.speeddeck.ui.SpeedActions
import za.co.hbit.speeddeck.ui.SpeedDeckTheme
import za.co.hbit.speeddeck.ui.SpeedScreen
import za.co.hbit.speeddeck.ui.TripModal
import za.co.hbit.speeddeck.ui.TripsModal

class MainActivity : AppCompatActivity() {
    private val model: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)
        setContent { SpeedDeckTheme { App() } }
    }

    override fun onStart() {
        super.onStart()
        model.engine.acquire(HOLDER)
    }

    override fun onResume() {
        super.onResume()
        // Permissions and the location switch may have changed while we were away.
        model.engine.refresh()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            model.engine.release(HOLDER)
            model.brightness = null
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.attributes = window.attributes.apply {
                screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun openSettings(action: String, ownPage: Boolean = false) {
        val intent = Intent(action)
        if (ownPage) intent.data = Uri.fromParts("package", packageName, null)
        runCatching { startActivity(intent) }
    }

    /** The system's brightness, roughly, as the starting point for a drag. */
    private fun systemBrightness(): Float = runCatching {
        SystemSettings.System.getInt(contentResolver, SystemSettings.System.SCREEN_BRIGHTNESS) / 255f
    }.getOrDefault(0.5f).coerceIn(0.02f, 1f)

    @Composable
    private fun App() {
        val live by model.engine.live.collectAsStateWithLifecycle()
        val settings by model.settings.collectAsStateWithLifecycle()
        val recording by model.recording.collectAsStateWithLifecycle()
        val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        var askedAt by remember { mutableLongStateOf(0L) }
        val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            model.engine.refresh()
            // An answer with no time to read a dialog means Android will not ask again.
            val silent = SystemClock.elapsedRealtime() - askedAt < 400
            if (silent && !granted(Manifest.permission.ACCESS_FINE_LOCATION) &&
                !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
            ) {
                openSettings(SystemSettings.ACTION_APPLICATION_DETAILS_SETTINGS, ownPage = true)
            }
        }
        fun requestLocation() {
            askedAt = SystemClock.elapsedRealtime()
            askLocation.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }

        // The trip records whether or not notifications are allowed.
        val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            TripService.start(this)
        }
        fun startTrip() {
            val prefs = getSharedPreferences("app", MODE_PRIVATE)
            when {
                !granted(Manifest.permission.ACCESS_FINE_LOCATION) -> requestLocation()
                model.engine.live.value.state == GpsState.LOCATION_OFF ->
                    openSettings(SystemSettings.ACTION_LOCATION_SOURCE_SETTINGS)
                Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS) &&
                    !prefs.getBoolean("asked_notifications", false) -> model.explainNotification = true
                else -> TripService.start(this)
            }
        }

        WindowState(landscape)

        // Registered here, not in the trip modal, so a result still arrives if Android
        // recreated the app while the file picker was open.
        val savedText = stringResource(R.string.export_saved)
        val failedText = stringResource(R.string.export_failed)
        val onSaved: (Uri?) -> Unit = { uri ->
            val pending = model.pendingExport
            model.pendingExport = null
            when {
                uri == null -> Unit
                pending == null -> toast(failedText)
                else -> model.save(uri, pending.first, pending.second) { ok -> toast(if (ok) savedText else failedText) }
            }
        }
        val saveGpx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportKind.GPX.mime), onSaved)
        val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportKind.CSV.mime), onSaved)
        val requestSave: (TripEntity, ExportKind) -> Unit = { trip, kind ->
            model.pendingExport = trip.id to kind
            (if (kind == ExportKind.GPX) saveGpx else saveCsv).launch(model.fileName(trip, kind))
        }

        BackHandler(enabled = model.modals.isNotEmpty() || model.hud) {
            if (model.modals.isNotEmpty()) model.closeTop() else model.hud = false
        }

        Box(Modifier.fillMaxSize()) {
            if (model.hud) {
                HudScreen(live, settings, onExit = { model.hud = false })
            } else {
                SpeedScreen(
                    live, settings, recording, model.brightness,
                    SpeedActions(
                        grant = ::requestLocation,
                        locationSettings = { openSettings(SystemSettings.ACTION_LOCATION_SOURCE_SETTINGS) },
                        startTrip = ::startTrip,
                        stopTrip = { TripService.stop(this@MainActivity) },
                        trips = { model.open(Modal.Trips) },
                        hud = { model.hud = true },
                        settings = { model.open(Modal.Settings) },
                        startBrightness = ::systemBrightness,
                        brightness = { model.brightness = it },
                    ),
                )
            }
            for (modal in model.modals) {
                key(modal) {
                    when (modal) {
                        Modal.Settings -> SettingsModal(model)
                        Modal.Trips -> TripsModal(model)
                        is Modal.Trip -> TripModal(model, modal.id, requestSave)
                        Modal.About -> AboutModal(model::closeTop)
                    }
                }
            }
        }

        if (model.explainNotification) {
            AlertDialog(
                onDismissRequest = { model.explainNotification = false },
                title = { Text(stringResource(R.string.notification_explain_title)) },
                text = { Text(stringResource(R.string.notification_explain)) },
                confirmButton = {
                    TextButton(onClick = {
                        model.explainNotification = false
                        getSharedPreferences("app", MODE_PRIVATE).edit { putBoolean("asked_notifications", true) }
                        if (Build.VERSION.SDK_INT >= 33) {
                            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }) { Text(stringResource(R.string.continue_button)) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        model.explainNotification = false
                        getSharedPreferences("app", MODE_PRIVATE).edit { putBoolean("asked_notifications", true) }
                        TripService.start(this@MainActivity)
                    }) { Text(stringResource(R.string.not_now)) }
                },
            )
        }
    }

    /**
     * Screen on, brightness, system bars and orientation. All of it belongs to the speed
     * screen: a modal over it gives the phone back its normal behaviour.
     */
    @Composable
    private fun WindowState(landscape: Boolean) {
        // Read so this runs again on every start: onStop clears the flags directly.
        val started = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value
            .isAtLeast(Lifecycle.State.STARTED)
        val onSpeedScreen = started && model.modals.isEmpty() && !model.explainNotification
        val hud = model.hud
        val brightness = model.brightness
        SideEffect {
            if (onSpeedScreen) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }

            val level = when {
                !onSpeedScreen -> null
                hud -> 1f
                else -> brightness
            } ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            if (window.attributes.screenBrightness != level) {
                window.attributes = window.attributes.apply { screenBrightness = level }
            }

            val bars = WindowCompat.getInsetsController(window, window.decorView)
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (onSpeedScreen && (landscape || hud)) {
                bars.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                bars.show(WindowInsetsCompat.Type.systemBars())
            }

            val orientation = if (hud) {
                ActivityInfo.SCREEN_ORIENTATION_LOCKED
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            if (requestedOrientation != orientation) requestedOrientation = orientation
        }
    }

    private companion object {
        const val HOLDER = "screen"
    }
}
