package za.co.hbit.speeddeck.about

// The small building blocks AboutScreen.kt uses, copied out of Disk Scout's Theme.kt,
// Components.kt and DualPaneScreen.kt and renamed with an "About" prefix so they can't
// clash with an app's own Card, Chip or Palette. To match another app's look, change the
// colours in AboutPalette; nothing else needs to change.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** SpeedDeck's OLED palette: pure black. [green] is the accent (cyan here). */
object AboutPalette {
    val background = Color(0xFF000000)
    val panel = Color(0xFF0F1214)
    val panelBorder = Color(0xFF283034)
    val line = Color(0xFF222A2E)
    val control = Color(0xFF171C1F)
    val controlBorder = Color(0xFF2E373C)
    val text = Color(0xFFF2F4F5)
    val textSoft = Color(0xFFDDE2E5)
    val muted = Color(0xFF8C969C)
    val dim = Color(0xFF6C767C)
    /** The accent: chips, links, version pill, bullets. Swap for each app's brand colour. */
    val green = Color(0xFF46D3E6)
}

fun aboutMono(size: Int, color: Color = AboutPalette.muted) =
    TextStyle(fontFamily = FontFamily.Monospace, fontSize = size.sp, color = color)

/** A full-width panel: 13 dp corners, 1 dp border. Every section sits in one. */
@Composable
fun AboutCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(AboutPalette.panel)
            .border(1.dp, AboutPalette.panelBorder, RoundedCornerShape(13.dp)),
    ) { content() }
}

/** Small upper-case monospace heading in the accent colour. */
@Composable
fun AboutEyebrow(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier, style = aboutMono(10, AboutPalette.green), letterSpacing = 1.4.sp)
}

/** A pill-shaped link button. */
@Composable
fun AboutChip(text: String, highlight: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Text(
        text,
        Modifier
            .clip(shape)
            .background(if (highlight) AboutPalette.green.copy(alpha = 0.14f) else AboutPalette.control)
            .border(1.dp, if (highlight) AboutPalette.green.copy(alpha = 0.5f) else AboutPalette.controlBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        color = if (highlight) AboutPalette.green else AboutPalette.textSoft,
        fontSize = 12.sp,
        maxLines = 1,
    )
}

/** A 40 dp accent-tinted button with a glyph, used for "Request bank details". */
@Composable
fun AboutActionButton(
    text: String,
    modifier: Modifier = Modifier,
    glyph: String = "◉",
    onClick: () -> Unit,
) {
    val color = AboutPalette.green
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier
            .height(40.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.38f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(glyph, color = color, fontSize = 12.sp)
        Spacer(Modifier.width(8.dp))
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
