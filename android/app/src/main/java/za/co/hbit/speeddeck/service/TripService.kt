package za.co.hbit.speeddeck.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import za.co.hbit.speeddeck.MainActivity
import za.co.hbit.speeddeck.R
import za.co.hbit.speeddeck.SpeedDeckApp
import za.co.hbit.speeddeck.settings.Settings
import za.co.hbit.speeddeck.speed.SpeedUnit
import za.co.hbit.speeddeck.trips.TripAccumulator
import za.co.hbit.speeddeck.trips.TripPoint
import za.co.hbit.speeddeck.trips.TripStatus
import za.co.hbit.speeddeck.ui.Formats

/** What the screen shows about the trip being recorded. */
data class Recording(val tripId: Long, val startElapsed: Long, val distanceM: Double = 0.0)

/** Records a trip in the foreground, so it carries on with the screen off. */
class TripService : LifecycleService() {
    private val app get() = application as SpeedDeckApp
    private var job: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_STOP -> finish()
            // Restarted by the system: it may not become a location service again from
            // the background, so close the trip at its last point.
            else -> {
                app.scope.launch { app.recovery.join(); app.trips.closeAbandoned() }
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    private fun start() {
        createChannel()
        val already = job != null
        try {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, notification(null, 0.0, Settings()),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } catch (e: Exception) {
            Log.w("SpeedDeck", "Could not start recording", e)
            if (!already) stopSelf()
            return
        }
        if (already) return
        wakeLock = ContextCompat.getSystemService(this, PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "speeddeck:trip")
            ?.apply { acquire(WAKE_LOCK_MILLIS) }
        job = lifecycleScope.launch { record() }
    }

    private suspend fun record() {
        app.recovery.join()
        val settings = app.settings.settings.first()
        val trip = app.trips.create(System.currentTimeMillis(), settings.zeroThresholdKmh)
        val totals = TripAccumulator(settings.zeroThresholdKmh)
        val pending = mutableListOf<TripPoint>()
        var current = Recording(trip.id, SystemClock.elapsedRealtime())
        _recording.value = current
        // A cached position from before the trip, or one out of order, is not part of it.
        var newestNanos = SystemClock.elapsedRealtimeNanos() - EARLIEST_FIX_NANOS

        suspend fun flush() {
            if (pending.isEmpty()) return
            val batch = pending.toList()
            pending.clear()
            // A write already under way finishes even if the trip is stopped meanwhile.
            withContext(NonCancellable) { app.trips.save(trip, batch, totals.summary) }
        }

        try {
            coroutineScope {
                // Subscribe before asking for fixes, so the first one is not missed.
                launch(start = CoroutineStart.UNDISPATCHED) {
                    app.engine.fixes.collect { fix ->
                        if (fix.elapsedNanos <= newestNanos) return@collect
                        newestNanos = fix.elapsedNanos
                        val point = TripPoint(
                            fix.timeMillis, fix.elapsedNanos / 1_000_000, fix.latitude, fix.longitude,
                            fix.speedMps, fix.accuracyM, fix.altitudeM,
                        )
                        totals.add(point)
                        pending.add(point)
                        current = current.copy(distanceM = totals.summary.distanceM)
                        _recording.value = current
                        if (pending.size >= BATCH) flush()
                    }
                }
                app.engine.acquire(HOLDER)
                // Notification and a time-based write, once a second.
                var ticks = 0
                while (true) {
                    delay(1000)
                    if (++ticks % BATCH == 0) flush()
                    val live = app.engine.live.value
                    val now = app.settings.settings.first()
                    ContextCompat.getSystemService(this@TripService, NotificationManager::class.java)
                        ?.notify(NOTIFICATION_ID, notification(live.speed.kmh, current.distanceM, now))
                }
            }
        } finally {
            withContext(NonCancellable) {
                flush()
                app.trips.trip(trip.id)?.let {
                    app.trips.close(it, if (stopRequested) TripStatus.COMPLETE else TripStatus.INTERRUPTED,
                        if (stopRequested) System.currentTimeMillis() else null)
                }
            }
        }
    }

    private var stopRequested = false

    private fun finish() {
        val running = job
        if (running == null) {
            stopSelf()
            return
        }
        stopRequested = true
        app.scope.launch {
            running.cancelAndJoin()
            job = null
            shutDown()
            ServiceCompat.stopForeground(this@TripService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun shutDown() {
        _recording.value = null
        app.engine.release(HOLDER)
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
    }

    override fun onDestroy() {
        // Destroyed without Stop: the cancelled job writes what is left and marks it interrupted.
        job?.cancel()
        job = null
        shutDown()
        super.onDestroy()
    }

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL, text(R.string.channel_trip), NotificationManager.IMPORTANCE_LOW)
        ContextCompat.getSystemService(this, NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    /** Strings in the language chosen in the app, also below Android 13. */
    private fun localised(): Context = ContextCompat.getContextForLanguage(this)

    private fun text(id: Int, vararg args: Any): String = localised().getString(id, *args)

    private fun notification(kmh: Double?, distanceM: Double, settings: Settings): Notification {
        val unit: SpeedUnit = settings.unit
        val formats = Formats(localised())
        val speed = kmh?.let { unit.fromKmh(it).roundToInt().toString() } ?: text(R.string.no_speed)
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, TripService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(text(R.string.notification_title, speed, formats.unit(unit)))
            .setContentText(text(R.string.notification_text, formats.distance(distanceM, unit)))
            .setContentIntent(open)
            .addAction(0, text(R.string.stop_trip), stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        private const val ACTION_START = "za.co.hbit.speeddeck.START_TRIP"
        private const val ACTION_STOP = "za.co.hbit.speeddeck.STOP_TRIP"
        private const val CHANNEL = "trip"
        private const val NOTIFICATION_ID = 1
        private const val HOLDER = "trip"
        private const val BATCH = 5
        /** A safety net only: far longer than any drive. */
        private const val WAKE_LOCK_MILLIS = 24 * 60 * 60 * 1000L
        private const val EARLIEST_FIX_NANOS = 2_000_000_000L

        private val _recording = MutableStateFlow<Recording?>(null)
        val recording: StateFlow<Recording?> = _recording.asStateFlow()

        /** Only call while the app is on screen, as a location service requires. */
        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, TripService::class.java).setAction(ACTION_START))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, TripService::class.java).setAction(ACTION_STOP))
        }
    }
}
