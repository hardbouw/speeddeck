package za.co.hbit.speeddeck.speed

/**
 * Over-speed with hysteresis: on after [requiredFixes] consecutive fixes above the limit,
 * off only once the speed drops below the limit minus [hysteresisKmh].
 */
class OverSpeedMonitor(
    private val hysteresisKmh: Double = 3.0,
    private val requiredFixes: Int = 2,
) {
    private var above = 0

    var active = false
        private set

    fun onFix(speedKmh: Double, limitKmh: Double, enabled: Boolean) {
        if (!enabled) {
            reset()
            return
        }
        above = if (speedKmh > limitKmh) above + 1 else 0
        if (!active && above >= requiredFixes) active = true
        if (active && speedKmh < limitKmh - hysteresisKmh) active = false
    }

    fun reset() {
        above = 0
        active = false
    }
}

/** One beep when a warning starts, then one every [intervalMs] while it lasts. */
class BeepSchedule(private val intervalMs: Long = 10_000) {
    private var lastBeepMs: Long? = null

    /** True when a beep should sound now. */
    fun due(active: Boolean, nowMs: Long): Boolean {
        if (!active) {
            lastBeepMs = null
            return false
        }
        val last = lastBeepMs
        if (last == null || nowMs - last >= intervalMs) {
            lastBeepMs = nowMs
            return true
        }
        return false
    }
}
