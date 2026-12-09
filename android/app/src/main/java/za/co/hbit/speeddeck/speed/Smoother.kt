package za.co.hbit.speeddeck.speed

import kotlin.math.pow

/**
 * Light exponential smoothing. [alphaAt1Hz] is the weight of a new sample at one sample a second;
 * for uneven intervals the weight is adjusted so the lag in seconds stays the same
 * (about 0.7 s on a steady ramp at the default).
 */
class Smoother(private val alphaAt1Hz: Double = 0.6) {
    private var value: Double? = null

    fun add(sample: Double, dtSeconds: Double): Double {
        val previous = value
        // After a reset, or a long gap, start from the sample itself.
        val next = if (previous == null || dtSeconds > MAX_GAP_SECONDS) {
            sample
        } else {
            val alpha = 1.0 - (1.0 - alphaAt1Hz).pow(dtSeconds.coerceAtLeast(0.0))
            previous + alpha * (sample - previous)
        }
        value = next
        return next
    }

    fun reset() {
        value = null
    }

    private companion object {
        const val MAX_GAP_SECONDS = 3.0
    }
}
