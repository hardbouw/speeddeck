package za.co.hbit.speeddeck.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import za.co.hbit.speeddeck.R
import za.co.hbit.speeddeck.settings.HudFlip
import za.co.hbit.speeddeck.speed.SpeedUnit

@Composable
private fun Heading(text: String) {
    Spacer(Modifier.height(14.dp))
    Text(text, color = Deck.muted, fontSize = 13.sp)
    Spacer(Modifier.height(6.dp))
}

/** A row of choices, one of them selected. */
@Composable
private fun <T> Choice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Deck.control).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        for ((value, label) in options) {
            val on = value == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) Deck.accent else Deck.control)
                    .clickable(role = Role.RadioButton) { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) Deck.black else Deck.text, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Deck.text, fontSize = 15.sp)
        Switch(checked, onChange, Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun Stepper(label: String, value: String, onLess: () -> Unit, onMore: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Deck.text, fontSize = 15.sp)
        val less = stringResource(R.string.decrease, label)
        val more = stringResource(R.string.increase, label)
        DeckButton("−", Modifier.size(48.dp).semantics { contentDescription = less }, onClick = onLess)
        Text(value, Modifier.width(88.dp), color = Deck.text, fontSize = 15.sp, textAlign = TextAlign.Center)
        DeckButton("+", Modifier.size(48.dp).semantics { contentDescription = more }, onClick = onMore)
    }
}

@Composable
fun SettingsModal(model: MainViewModel) {
    val context = LocalContext.current
    val formats = remember(context) { Formats(context) }
    val settings by model.settings.collectAsStateWithLifecycle()
    val unit = settings.unit
    val zero = unit.fromKmh(settings.zeroThresholdKmh).roundToInt()
    val limit = unit.fromKmh(settings.limitKmh).roundToInt()
    // Steps are whole numbers of the unit on screen.
    fun setZero(value: Int) = model.update { it.copy(zeroThresholdKmh = unit.toKmh(value.coerceIn(0, 10).toDouble())) }
    fun setLimit(value: Int) = model.update { it.copy(limitKmh = unit.toKmh(value.coerceIn(10, 250).toDouble())) }

    Modal(stringResource(R.string.settings), model::closeTop) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            Heading(stringResource(R.string.settings_units))
            Choice(SpeedUnit.entries.map { it to formats.unit(it) }, unit) { chosen -> model.update { it.copy(unit = chosen) } }
            Spacer(Modifier.height(8.dp))
            Stepper(stringResource(R.string.settings_zero), "$zero ${formats.unit(unit)}", { setZero(zero - 1) }, { setZero(zero + 1) })
            SwitchRow(stringResource(R.string.settings_warning), settings.warningEnabled) { on ->
                model.update { it.copy(warningEnabled = on) }
            }
            // Up and down in fives, landing on round numbers.
            Stepper(
                stringResource(R.string.settings_limit), "$limit ${formats.unit(unit)}",
                { setLimit((limit - 1) / 5 * 5) }, { setLimit(limit / 5 * 5 + 5) },
            )
            Heading(stringResource(R.string.settings_flip))
            Choice(
                listOf(
                    HudFlip.VERTICAL to stringResource(R.string.flip_vertical),
                    HudFlip.HORIZONTAL to stringResource(R.string.flip_horizontal),
                ),
                settings.hudFlip,
            ) { chosen -> model.update { it.copy(hudFlip = chosen) } }
            SwitchRow(stringResource(R.string.settings_start_hud), settings.startInHud) { on ->
                model.update { it.copy(startInHud = on) }
            }

            Heading(stringResource(R.string.settings_language))
            val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            val language = when {
                tag.startsWith("af") -> "af-ZA"
                tag.startsWith("en") -> "en-ZA"
                else -> ""
            }
            Choice(
                listOf(
                    "" to stringResource(R.string.language_system),
                    "en-ZA" to stringResource(R.string.language_en),
                    "af-ZA" to stringResource(R.string.language_af),
                ),
                language,
            ) { chosen -> AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(chosen)) }

            Spacer(Modifier.height(20.dp))
            DeckButton(stringResource(R.string.about), Modifier.fillMaxWidth()) { model.open(Modal.About) }
        }
    }
}
