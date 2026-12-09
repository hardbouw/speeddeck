package za.co.hbit.speeddeck.speed

data class TrackerConfig(
    val zeroThresholdKmh: Double = 2.0,
    val limitKmh: Double = 120.0,
    val warningEnabled: Boolean = false,
)

/** How old the newest fix is. */
enum class Freshness { WAITING, LIVE, STALE, NO_FIX }

data class SpeedSnapshot(
    val freshness: Freshness = Freshness.WAITING,
    /** Smoothed speed; null while there is nothing that may be shown. */
    val kmh: Double? = null,
    val accuracyMps: Float? = null,
    val overSpeed: Boolean = false,
)

/**
 * Turns raw GPS speeds into what the screen shows. Times are nanoseconds of the monotonic
 * clock (Android's elapsedRealtimeNanos), never the wall clock.
 */
class SpeedTracker(var config: TrackerConfig = TrackerConfig()) {
    private val smoother = Smoother()
    private val overSpeed = OverSpeedMonitor()
    private var lastFixNanos: Long? = null
    private var kmh = 0.0
    private var accuracyMps: Float? = null

    fun onFix(fixNanos: Long, speedMps: Float, speedAccuracyMps: Float?, nowNanos: Long) {
        val last = lastFixNanos
        // Out of order, or already too old to show (a cached fix handed out at start-up).
        if (last != null && fixNanos <= last) return
        if (nowNanos - fixNanos > NO_FIX_NANOS) return

        val dt = if (last == null) Double.MAX_VALUE else (fixNanos - last) / 1e9
        if (last != null && fixNanos - last > NO_FIX_NANOS) clear()
        lastFixNanos = fixNanos
        accuracyMps = speedAccuracyMps

        val raw = speedMps.toDouble() * 3.6
        kmh = if (raw < config.zeroThresholdKmh) {
            smoother.reset()
            0.0
        } else {
            smoother.add(raw, dt)
        }
        overSpeed.onFix(kmh, config.limitKmh, config.warningEnabled)
    }

    fun snapshot(nowNanos: Long): SpeedSnapshot {
        val last = lastFixNanos ?: return SpeedSnapshot()
        val age = nowNanos - last
        if (age > NO_FIX_NANOS) {
            clear()
            return SpeedSnapshot(Freshness.NO_FIX)
        }
        return SpeedSnapshot(
            freshness = if (age > STALE_NANOS) Freshness.STALE else Freshness.LIVE,
            kmh = kmh,
            accuracyMps = accuracyMps,
            overSpeed = config.warningEnabled && overSpeed.active,
        )
    }

    /** Forget everything, e.g. when location updates stop. */
    fun reset() {
        clear()
        lastFixNanos = null
    }

    private fun clear() {
        smoother.reset()
        overSpeed.reset()
    }

    companion object {
        const val STALE_NANOS = 2_500_000_000L
        const val NO_FIX_NANOS = 5_000_000_000L
    }
}
