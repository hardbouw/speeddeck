package za.co.hbit.speeddeck.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** SpeedDeck on OLED: pure black, one cyan accent, red only for over-speed and deleting. */
object Deck {
    val accent = Color(0xFF46D3E6)
    val black = Color(0xFF000000)
    val panel = Color(0xFF0F1214)
    val control = Color(0xFF171C1F)
    val border = Color(0xFF2E373C)
    val text = Color(0xFFF2F4F5)
    val muted = Color(0xFF8C969C)
    val dim = Color(0xFF667076)
    val stale = Color(0xFF5C6266)
    val over = Color(0xFFFF3B30)
}

@Composable
fun SpeedDeckTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Deck.accent,
            onPrimary = Deck.black,
            secondary = Deck.accent,
            background = Deck.black,
            onBackground = Deck.text,
            surface = Deck.panel,
            onSurface = Deck.text,
            onSurfaceVariant = Deck.muted,
            surfaceContainer = Deck.panel,
            surfaceContainerHigh = Deck.panel,
            surfaceContainerHighest = Deck.control,
            outline = Deck.border,
            error = Deck.over,
        ),
        content = content,
    )
}
