package za.co.hbit.speeddeck.ui

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * The speed, as large as three digits fit. Tabular figures and a size taken from "888"
 * keep it from jumping as the number changes. [below] sits directly under the digits.
 */
@Composable
fun SpeedDigits(
    text: String,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
    belowHeight: Dp = 56.dp,
    below: @Composable () -> Unit = {},
) {
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            fontFeatureSettings = "tnum"
            textAlign = Paint.Align.CENTER
        }
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val bounds = Rect()
        paint.textSize = 100f
        paint.getTextBounds("888", 0, 3, bounds)
        val advance = paint.measureText("888")
        val width = with(density) { maxWidth.toPx() }
        val room = with(density) { (maxHeight - belowHeight - 12.dp).toPx() }.coerceAtLeast(1f)
        val scale = min(width * 0.97f / advance, room / bounds.height())
        val digitHeight = bounds.height() * scale
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { digitHeight.toDp() } + 12.dp)
                    .semantics { contentDescription = description },
            ) {
                paint.textSize = 100f * scale
                paint.color = color.toArgb()
                drawIntoCanvas {
                    it.nativeCanvas.drawText(text, size.width / 2, (size.height + digitHeight) / 2, paint)
                }
            }
            below()
        }
    }
}
