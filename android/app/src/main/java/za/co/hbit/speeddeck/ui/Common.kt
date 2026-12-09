package za.co.hbit.speeddeck.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import za.co.hbit.speeddeck.R

/** A big flat button, easy to hit on a car mount. */
@Composable
fun DeckButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Deck.text,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (filled) color else Deck.control)
            .border(1.dp, if (filled) color else Deck.border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (filled) Deck.black else color,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A modal over the speed screen: a title, a close button and the content. [wide] modals
 * use the whole screen on any phone.
 */
@Composable
fun Modal(
    title: String,
    onClose: () -> Unit,
    wide: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(if (wide) Deck.black else Color(0xE6000000))
            .pointerInput(onClose) { detectTapGestures { onClose() } }
            .systemBarsPadding()
            .displayCutoutPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(if (wide) 0.dp else 16.dp)
        Column(
            Modifier
                .then(if (wide) Modifier.fillMaxSize() else Modifier.padding(10.dp).widthIn(max = 640.dp).fillMaxWidth())
                .clip(shape)
                .background(if (wide) Deck.black else Deck.panel)
                .border(1.dp, if (wide) Color.Transparent else Deck.border, shape)
                // Taps inside the modal stay inside it.
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, Modifier.weight(1f), color = Deck.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                DeckButton(stringResource(R.string.close), onClick = onClose)
            }
            content()
        }
    }
}
