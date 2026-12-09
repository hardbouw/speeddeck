package za.co.hbit.speeddeck.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import za.co.hbit.speeddeck.R
import za.co.hbit.speeddeck.speed.SpeedUnit
import za.co.hbit.speeddeck.trips.ChartSample

/** Speed over the trip, with the lowest and highest speed and the first and last time. */
@Composable
fun SpeedChart(samples: List<ChartSample>, unit: SpeedUnit, startMillis: Long, formats: Formats) {
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.chart_title, formats.unit(unit)), color = Deck.muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        if (samples.size < 2) {
            Text(stringResource(R.string.chart_empty), color = Deck.dim, fontSize = 13.sp)
            return@Column
        }
        val low = samples.minOf { it.speedMps }
        val high = samples.maxOf { it.speedMps }
        val lowText = unit.speed(low.toDouble()).roundToInt().toString()
        val highText = unit.speed(high.toDouble()).roundToInt().toString()
        val first = samples.first().elapsedMillis
        val span = (samples.last().elapsedMillis - first).coerceAtLeast(1)
        val description = stringResource(R.string.chart_description, lowText, highText, formats.unit(unit))
        Text(highText, color = Deck.text, fontSize = 12.sp)
        Canvas(Modifier.fillMaxWidth().height(160.dp).semantics { contentDescription = description }) {
            val top = high.coerceAtLeast(1f)
            val floor = low.coerceAtMost(top - 1f)
            fun at(s: ChartSample) = Offset(
                (s.elapsedMillis - first).toFloat() / span * size.width,
                size.height - (s.speedMps - floor) / (top - floor) * size.height,
            )
            val dashes = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            drawLine(Deck.border, Offset(0f, 0f), Offset(size.width, 0f), pathEffect = dashes)
            drawLine(Deck.border, Offset(0f, size.height), Offset(size.width, size.height))
            val path = Path()
            samples.forEachIndexed { i, sample ->
                val p = at(sample)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, Deck.accent, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Text(lowText, color = Deck.text, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth()) {
            Text(formats.time(startMillis), Modifier.weight(1f), color = Deck.dim, fontSize = 11.sp)
            Text(formats.time(startMillis + span), color = Deck.dim, fontSize = 11.sp)
        }
    }
}
