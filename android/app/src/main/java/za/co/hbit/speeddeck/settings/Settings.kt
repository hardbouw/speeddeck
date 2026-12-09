package za.co.hbit.speeddeck.settings

import za.co.hbit.speeddeck.speed.SpeedUnit
import za.co.hbit.speeddeck.speed.TrackerConfig

/** Which way the HUD is mirrored for the windscreen. */
enum class HudFlip { VERTICAL, HORIZONTAL }

data class Settings(
    val unit: SpeedUnit = SpeedUnit.KMH,
    /** Stored in km/h whatever the display unit is. */
    val zeroThresholdKmh: Double = 2.0,
    val limitKmh: Double = 120.0,
    val warningEnabled: Boolean = false,
    val startInHud: Boolean = false,
    val hudFlip: HudFlip = HudFlip.VERTICAL,
) {
    val tracker get() = TrackerConfig(zeroThresholdKmh, limitKmh, warningEnabled)
}
