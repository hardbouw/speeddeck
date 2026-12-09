package za.co.hbit.speeddeck.speed

/** The unit speeds are shown in; distances follow it (km, mi, nmi). */
enum class SpeedUnit(private val perMps: Double, private val metresPerDistanceUnit: Double) {
    KMH(3.6, 1000.0),
    MPH(2.23694, 1609.344),
    KNOTS(1.94384, 1852.0);

    fun speed(mps: Double): Double = mps * perMps

    fun distance(metres: Double): Double = metres / metresPerDistanceUnit

    fun fromKmh(kmh: Double): Double = kmh / 3.6 * perMps

    fun toKmh(value: Double): Double = value / perMps * 3.6
}
