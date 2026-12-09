package za.co.hbit.speeddeck.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import za.co.hbit.speeddeck.speed.SpeedUnit

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.dataStore

    private object Keys {
        val unit = stringPreferencesKey("unit")
        val zeroThreshold = doublePreferencesKey("zero_threshold_kmh")
        val limit = doublePreferencesKey("limit_kmh")
        val warning = booleanPreferencesKey("warning")
        val startInHud = booleanPreferencesKey("start_in_hud")
        val hudFlip = stringPreferencesKey("hud_flip")
    }

    val settings: Flow<Settings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    suspend fun update(change: (Settings) -> Settings) {
        store.edit { prefs ->
            val s = change(prefs.toSettings())
            prefs[Keys.unit] = s.unit.name
            prefs[Keys.zeroThreshold] = s.zeroThresholdKmh
            prefs[Keys.limit] = s.limitKmh
            prefs[Keys.warning] = s.warningEnabled
            prefs[Keys.startInHud] = s.startInHud
            prefs[Keys.hudFlip] = s.hudFlip.name
        }
    }

    private fun Preferences.toSettings(): Settings {
        val d = Settings()
        return Settings(
            unit = this[Keys.unit]?.let { name -> SpeedUnit.entries.find { it.name == name } } ?: d.unit,
            zeroThresholdKmh = this[Keys.zeroThreshold] ?: d.zeroThresholdKmh,
            limitKmh = this[Keys.limit] ?: d.limitKmh,
            warningEnabled = this[Keys.warning] ?: d.warningEnabled,
            startInHud = this[Keys.startInHud] ?: d.startInHud,
            hudFlip = this[Keys.hudFlip]?.let { name -> HudFlip.entries.find { it.name == name } } ?: d.hudFlip,
        )
    }
}
