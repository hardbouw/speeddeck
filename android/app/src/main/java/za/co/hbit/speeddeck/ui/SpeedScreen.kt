package za.co.hbit.speeddeck.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import za.co.hbit.speeddeck.R
import za.co.hbit.speeddeck.service.LiveSpeed
import za.co.hbit.speeddeck.service.Recording
import za.co.hbit.speeddeck.settings.HudFlip
import za.co.hbit.speeddeck.settings.Settings
import za.co.hbit.speeddeck.speed.GpsState

/** What the digits say and in which colour. */
private data class Reading(val text: String, val color: Color)

@Composable
private fun reading(live: LiveSpeed, settings: Settings): Reading {
    val kmh = live.speed.kmh
    val showing = live.state == GpsState.LIVE || live.state == GpsState.STALE
    if (!showing || kmh == null) return Reading(stringResource(R.string.no_speed), Deck.stale)
    val color = when {
        live.state == GpsState.STALE -> Deck.stale
        live.speed.overSpeed -> Deck.over
        else -> Deck.text
    }
    return Reading(settings.unit.fromKmh(kmh).roundToInt().toString(), color)
}

/** Moves everything a few pixels about once a minute, so nothing burns into the OLED. */
@Composable
fun Modifier.burnInShift(): Modifier {
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            step++
        }
    }
    val shifts = listOf(0 to 0, 5 to 3, 0 to 6, -5 to 3, -5 to -3, 0 to -6, 5 to -3)
    val (x, y) = shifts[step % shifts.size]
    return offset { IntOffset(x, y) }
}

@Composable
private fun StatusLine(state: GpsState, onGrant: () -> Unit, onLocationSettings: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(
        when (state) {
            GpsState.LIVE -> R.string.state_live
            GpsState.WAITING -> R.string.state_waiting
            GpsState.STALE -> R.string.state_stale
            GpsState.NO_FIX -> R.string.state_no_fix
            GpsState.NO_PERMISSION -> R.string.state_no_permission
            GpsState.APPROXIMATE_ONLY -> R.string.state_approximate
            GpsState.LOCATION_OFF -> R.string.state_location_off
        },
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            color = if (state == GpsState.LIVE) Deck.dim else Deck.accent,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
        val action = when (state) {
            GpsState.NO_PERMISSION -> stringResource(R.string.grant) to onGrant
            GpsState.APPROXIMATE_ONLY -> stringResource(R.string.grant_precise) to onGrant
            GpsState.LOCATION_OFF -> stringResource(R.string.location_settings) to onLocationSettings
            else -> null
        }
        if (action != null) {
            Spacer(Modifier.height(8.dp))
            DeckButton(action.first, color = Deck.accent, filled = true, onClick = action.second)
        }
    }
}

/** Accuracy and satellites. */
@Composable
private fun SignalLine(live: LiveSpeed, settings: Settings) {
    val context = LocalContext.current
    val formats = remember(context) { Formats(context) }
    val parts = buildList {
        live.speed.accuracyMps?.let {
            val value = String.format(formats.locale, "%.1f", settings.unit.speed(it.toDouble()))
            add(stringResource(R.string.accuracy, value, formats.unit(settings.unit)))
        }
        live.satellites?.let { add(pluralStringResource(R.plurals.satellites, it, it)) }
    }
    Text(parts.joinToString(" · "), color = Deck.dim, fontSize = 13.sp, textAlign = TextAlign.Center)
}

@Composable
private fun RecordingLine(recording: Recording, settings: Settings) {
    val context = LocalContext.current
    val formats = remember(context) { Formats(context) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(500)
        }
    }
    Text(
        stringResource(
            R.string.recording_line,
            formats.duration(now - recording.startElapsed),
            formats.distance(recording.distanceM, settings.unit),
        ),
        color = Deck.over.copy(alpha = 0.85f),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun UnitLine(settings: Settings) {
    val context = LocalContext.current
    val formats = remember(context) { Formats(context) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(formats.unit(settings.unit), color = Deck.dim, fontSize = 24.sp)
        if (settings.warningEnabled) {
            Text(
                stringResource(R.string.limit_label, settings.unit.fromKmh(settings.limitKmh).roundToInt().toString()),
                color = Deck.dim,
                fontSize = 13.sp,
            )
        }
    }
}

/** The digits, dragged up and down to set the screen brightness. */
@Composable
private fun DraggableDigits(
    reading: Reading,
    settings: Settings,
    brightness: Float?,
    startBrightness: () -> Float,
    onBrightness: (Float) -> Unit,
    modifier: Modifier,
    belowHeight: androidx.compose.ui.unit.Dp,
) {
    val context = LocalContext.current
    val formats = remember(context) { Formats(context) }
    var changes by remember { mutableIntStateOf(0) }
    var showLevel by remember { mutableStateOf(false) }
    LaunchedEffect(changes) {
        if (changes > 0) {
            showLevel = true
            delay(1500)
            showLevel = false
        }
    }
    val current by rememberUpdatedState(brightness)
    val start by rememberUpdatedState(startBrightness)
    val set by rememberUpdatedState(onBrightness)
    Box(
        modifier.pointerInput(Unit) {
            var level = 0.5f
            detectVerticalDragGestures(onDragStart = { level = current ?: start() }) { change, amount ->
                change.consume()
                // A drag over most of the height covers the whole range.
                level = (level - amount / (size.height * 0.8f)).coerceIn(0.02f, 1f)
                set(level)
                changes++
            }
        },
    ) {
        SpeedDigits(
            reading.text,
            reading.color,
            stringResource(R.string.speed_description, reading.text, formats.unit(settings.unit)),
            Modifier.fillMaxSize(),
            belowHeight = belowHeight,
        ) { UnitLine(settings) }
        if (showLevel && brightness != null) {
            val percent = (brightness * 100).roundToInt()
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Deck.control)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.brightness, percent), color = Deck.text, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                Box(Modifier.width(160.dp).height(6.dp).background(Deck.border)) {
                    Box(Modifier.fillMaxWidth(brightness).height(6.dp).background(Deck.accent))
                }
            }
        }
    }
}

data class SpeedActions(
    val grant: () -> Unit,
    val locationSettings: () -> Unit,
    val startTrip: () -> Unit,
    val stopTrip: () -> Unit,
    val trips: () -> Unit,
    val hud: () -> Unit,
    val settings: () -> Unit,
    val startBrightness: () -> Float,
    val brightness: (Float) -> Unit,
)

@Composable
private fun TripButton(recording: Recording?, actions: SpeedActions, modifier: Modifier) {
    if (recording == null) {
        DeckButton(stringResource(R.string.start_trip), modifier, Deck.accent, filled = true, onClick = actions.startTrip)
    } else {
        DeckButton(stringResource(R.string.stop_trip), modifier, Deck.over, filled = true, onClick = actions.stopTrip)
    }
}

@Composable
fun SpeedScreen(
    live: LiveSpeed,
    settings: Settings,
    recording: Recording?,
    brightness: Float?,
    actions: SpeedActions,
) {
    val reading = reading(live, settings)
    BoxWithConstraints(Modifier.fillMaxSize().background(Deck.black)) {
        if (maxWidth > maxHeight) {
            // The dash layout: system bars are hidden, only a camera cut-out needs room.
            Row(Modifier.fillMaxSize().displayCutoutPadding().padding(8.dp).burnInShift()) {
                DraggableDigits(
                    reading, settings, brightness, actions.startBrightness, actions.brightness,
                    Modifier.weight(1f).fillMaxHeight(), belowHeight = 52.dp,
                )
                Column(
                    Modifier.width(184.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                ) {
                    StatusLine(live.state, actions.grant, actions.locationSettings, Modifier.fillMaxWidth())
                    SignalLine(live, settings)
                    if (recording != null) RecordingLine(recording, settings)
                    TripButton(recording, actions, Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DeckButton(stringResource(R.string.trips), Modifier.weight(1f), onClick = actions.trips)
                        DeckButton(stringResource(R.string.hud), Modifier.weight(1f), onClick = actions.hud)
                    }
                    DeckButton(stringResource(R.string.settings), Modifier.fillMaxWidth(), onClick = actions.settings)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().systemBarsPadding().displayCutoutPadding().padding(10.dp).burnInShift(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StatusLine(live.state, actions.grant, actions.locationSettings, Modifier.fillMaxWidth().padding(top = 8.dp))
                DraggableDigits(
                    reading, settings, brightness, actions.startBrightness, actions.brightness,
                    Modifier.weight(1f).fillMaxWidth(), belowHeight = 60.dp,
                )
                SignalLine(live, settings)
                Spacer(Modifier.height(6.dp))
                if (recording != null) RecordingLine(recording, settings)
                Spacer(Modifier.height(10.dp))
                TripButton(recording, actions, Modifier.fillMaxWidth().height(60.dp))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeckButton(stringResource(R.string.trips), Modifier.weight(1f), onClick = actions.trips)
                    DeckButton(stringResource(R.string.hud), Modifier.weight(1f), onClick = actions.hud)
                    DeckButton(stringResource(R.string.settings), Modifier.weight(1.4f), onClick = actions.settings)
                }
            }
        }
    }
}

/** Only the digits and the unit, mirrored so they read the right way round in the windscreen. */
@Composable
fun HudScreen(live: LiveSpeed, settings: Settings, onExit: () -> Unit) {
    val context = LocalContext.current
    val formats = remember(context) { Formats(context) }
    val reading = reading(live, settings)
    var taps by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf(true) }
    LaunchedEffect(taps) {
        hint = true
        delay(3000)
        hint = false
    }
    val exit by rememberUpdatedState(onExit)
    Box(
        Modifier
            .fillMaxSize()
            .background(Deck.black)
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { exit() }, onTap = { taps++ }) },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (settings.hudFlip == HudFlip.VERTICAL) scaleY = -1f else scaleX = -1f
                }
                .displayCutoutPadding()
                .padding(12.dp)
                .burnInShift(),
        ) {
            SpeedDigits(
                reading.text,
                reading.color,
                stringResource(R.string.speed_description, reading.text, formats.unit(settings.unit)),
                Modifier.fillMaxSize(),
                belowHeight = 56.dp,
            ) { Text(formats.unit(settings.unit), color = Deck.muted, fontSize = 32.sp) }
        }
        if (hint) {
            // Not mirrored: this is for the finger on the phone, not the windscreen.
            Text(
                stringResource(R.string.hud_hint),
                Modifier.align(Alignment.BottomCenter).padding(24.dp),
                color = Deck.dim,
                fontSize = 13.sp,
            )
        }
    }
}
