package za.co.hbit.speeddeck.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import za.co.hbit.speeddeck.R
import za.co.hbit.speeddeck.about.AboutScreen

/** The shared About section, full screen. */
@Composable
fun AboutModal(onClose: () -> Unit) {
    val context = LocalContext.current
    Modal(stringResource(R.string.about), onClose, wide = true) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AboutScreen(onMessage = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() })
        }
    }
}
