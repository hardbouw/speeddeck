package za.co.hbit.speeddeck.ui

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import za.co.hbit.speeddeck.R
import za.co.hbit.speeddeck.trips.ChartSample
import za.co.hbit.speeddeck.trips.TripEntity
import za.co.hbit.speeddeck.trips.TripStatus
import za.co.hbit.speeddeck.trips.downsample

@Composable
private fun statusText(status: TripStatus) = stringResource(
    when (status) {
        TripStatus.RECORDING -> R.string.status_recording
        TripStatus.COMPLETE -> R.string.status_complete
        TripStatus.INTERRUPTED -> R.string.status_interrupted
    },
)

private val columns = floatArrayOf(1.55f, 1f, 1.15f, 0.65f, 0.75f)

@Composable
fun TripsModal(model: MainViewModel) {
    val context = LocalContext.current
    val formats = remember(context) { Formats(context) }
    val trips by model.trips.collectAsStateWithLifecycle()
    val settings by model.settings.collectAsStateWithLifecycle()
    Modal(stringResource(R.string.trips), model::closeTop, wide = true) {
        if (trips.isEmpty()) {
            Text(stringResource(R.string.trips_empty), Modifier.padding(16.dp), color = Deck.muted, fontSize = 15.sp)
            return@Modal
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val headings = listOf(
                stringResource(R.string.col_date), stringResource(R.string.col_duration),
                stringResource(R.string.col_distance), stringResource(R.string.col_max), "",
            )
            headings.forEachIndexed { i, heading ->
                Text(heading, Modifier.weight(columns[i]), color = Deck.dim, fontSize = 11.sp, maxLines = 1)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Deck.border))
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(trips, key = { it.id }) { trip ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { model.open(Modal.Trip(trip.id)) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(columns[0])) {
                        Text(formats.date(trip.startMillis), color = Deck.text, fontSize = 13.sp)
                        Text(formats.time(trip.startMillis), color = Deck.muted, fontSize = 12.sp)
                        if (trip.status != TripStatus.COMPLETE) {
                            Text(statusText(trip.status), color = Deck.over, fontSize = 11.sp)
                        }
                    }
                    val live = trip.status == TripStatus.RECORDING
                    Text(
                        if (live) "…" else formats.duration(trip.durationMillis),
                        Modifier.weight(columns[1]), color = Deck.text, fontSize = 13.sp,
                    )
                    Text(
                        formats.distance(trip.distanceM, settings.unit),
                        Modifier.weight(columns[2]), color = Deck.text, fontSize = 13.sp,
                    )
                    Text(
                        settings.unit.speed(trip.maxSpeedMps.toDouble()).roundToInt().toString(),
                        Modifier.weight(columns[3]), color = Deck.text, fontSize = 13.sp,
                    )
                    Text(
                        stringResource(R.string.view),
                        Modifier.weight(columns[4]), color = Deck.accent, fontSize = 13.sp, textAlign = TextAlign.End,
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Deck.control))
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, Modifier.weight(1f), color = Deck.muted, fontSize = 14.sp)
        Text(value, color = Deck.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TripModal(model: MainViewModel, tripId: Long) {
    val context = LocalContext.current
    val formats = remember(context) { Formats(context) }
    val trips by model.trips.collectAsStateWithLifecycle()
    val settings by model.settings.collectAsStateWithLifecycle()
    var loaded by remember { mutableStateOf<TripEntity?>(null) }
    var samples by remember { mutableStateOf<List<ChartSample>?>(null) }
    // The list keeps a trip that is still recording up to date.
    val trip = trips.firstOrNull { it.id == tripId } ?: loaded
    LaunchedEffect(tripId, trip?.pointCount, trip?.status) {
        loaded = model.trip(tripId)
        val points = model.points(tripId)
        val start = points.firstOrNull()?.elapsedMillis ?: 0
        samples = downsample(points.map { ChartSample(it.elapsedMillis - start, it.speedMps) })
    }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val saved = stringResource(R.string.export_saved)
    val failed = stringResource(R.string.export_failed)
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    val onSaved: (android.net.Uri?) -> Unit = { uri ->
        val pending = model.pendingExport
        if (uri != null && pending != null) {
            model.save(uri, pending.first, pending.second) { ok -> toast(if (ok) saved else failed) }
        }
        model.pendingExport = null
    }
    val saveGpx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportKind.GPX.mime), onSaved)
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportKind.CSV.mime), onSaved)

    fun share(trip: TripEntity, kind: ExportKind) {
        model.share(trip, kind) { uri ->
            if (uri == null) {
                toast(failed)
                return@share
            }
            val send = Intent(Intent.ACTION_SEND)
                .setType(kind.mime)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri(null, uri)
            context.startActivity(Intent.createChooser(send, null))
        }
    }

    Modal(stringResource(R.string.trip_title), model::closeTop, wide = true) {
        if (trip == null) return@Modal
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Stat(stringResource(R.string.stat_start), formats.dateTime(trip.startMillis))
            trip.endMillis?.let { Stat(stringResource(R.string.stat_end), formats.dateTime(it)) }
            if (trip.endMillis != null) {
                Stat(stringResource(R.string.stat_duration), formats.duration(trip.durationMillis))
            }
            Stat(stringResource(R.string.stat_moving), formats.duration(trip.movingMillis))
            Stat(stringResource(R.string.stat_distance), formats.distance(trip.distanceM, settings.unit))
            Stat(stringResource(R.string.stat_max), formats.speed(trip.maxSpeedMps.toDouble(), settings.unit))
            Stat(stringResource(R.string.stat_average), formats.speed(trip.averageMovingMps, settings.unit))
            Stat(stringResource(R.string.stat_points), trip.pointCount.toString())
            Stat(stringResource(R.string.stat_status), statusText(trip.status))
            Spacer(Modifier.height(12.dp))
            samples?.let { SpeedChart(it, settings.unit, trip.startMillis, formats) }
            Spacer(Modifier.height(14.dp))
            val gap = Arrangement.spacedBy(8.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
                DeckButton(stringResource(R.string.save_gpx), Modifier.weight(1f)) {
                    model.pendingExport = trip.id to ExportKind.GPX
                    saveGpx.launch(model.fileName(trip, ExportKind.GPX))
                }
                DeckButton(stringResource(R.string.share_gpx), Modifier.weight(1f)) { share(trip, ExportKind.GPX) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
                DeckButton(stringResource(R.string.save_csv), Modifier.weight(1f)) {
                    model.pendingExport = trip.id to ExportKind.CSV
                    saveCsv.launch(model.fileName(trip, ExportKind.CSV))
                }
                DeckButton(stringResource(R.string.share_csv), Modifier.weight(1f)) { share(trip, ExportKind.CSV) }
            }
            if (trip.status != TripStatus.RECORDING) {
                Spacer(Modifier.height(8.dp))
                DeckButton(stringResource(R.string.delete), Modifier.fillMaxWidth(), color = Deck.over) {
                    confirmDelete = true
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            text = { Text(stringResource(R.string.delete_confirm)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; model.delete(tripId) }) {
                    Text(stringResource(R.string.delete), color = Deck.over)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
