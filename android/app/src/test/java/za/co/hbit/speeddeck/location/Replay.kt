package za.co.hbit.speeddeck.location

import kotlinx.coroutines.flow.collect
import za.co.hbit.speeddeck.speed.SpeedSnapshot
import za.co.hbit.speeddeck.speed.SpeedTracker

/** Feeds a source into a tracker as if each fix arrived the moment it was taken. */
suspend fun SpeedTracker.follow(source: LocationSource, onSnapshot: (Fix, SpeedSnapshot) -> Unit) {
    source.fixes().collect { fix ->
        onFix(fix.elapsedNanos, fix.speedMps, fix.speedAccuracyMps, fix.elapsedNanos)
        onSnapshot(fix, snapshot(fix.elapsedNanos))
    }
}
