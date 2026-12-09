package za.co.hbit.speeddeck.speed

/** What the speed screen is doing; each has its own status text. */
enum class GpsState { NO_PERMISSION, APPROXIMATE_ONLY, LOCATION_OFF, WAITING, LIVE, STALE, NO_FIX }

fun gpsState(fineGranted: Boolean, coarseGranted: Boolean, locationOn: Boolean, freshness: Freshness): GpsState = when {
    !fineGranted && coarseGranted -> GpsState.APPROXIMATE_ONLY
    !fineGranted -> GpsState.NO_PERMISSION
    !locationOn -> GpsState.LOCATION_OFF
    freshness == Freshness.LIVE -> GpsState.LIVE
    freshness == Freshness.STALE -> GpsState.STALE
    freshness == Freshness.NO_FIX -> GpsState.NO_FIX
    else -> GpsState.WAITING
}
