package za.co.hbit.speeddeck.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * The over-speed beep, generated in code. It plays as navigation guidance, so music ducks
 * and a car's Bluetooth plays it.
 */
class Beeper(context: Context) {
    private val audio = ContextCompat.getSystemService(context.applicationContext, AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()

    private val samples: ShortArray = tone()

    private val release = Runnable { stop() }
    private var track: AudioTrack? = null

    fun beep() {
        stop()
        runCatching {
            val player = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            player.write(samples, 0, samples.size)
            track = player
            audio?.requestAudioFocus(focus)
            player.play()
            handler.postDelayed(release, DURATION_MS + 300L)
        }.onFailure { Log.w("SpeedDeck", "Could not play the warning beep", it) }
    }

    private fun stop() {
        handler.removeCallbacks(release)
        track?.let {
            runCatching { it.release() }
            audio?.abandonAudioFocusRequest(focus)
        }
        track = null
    }

    /** Two short pips, faded at the edges so they don't click. */
    private fun tone(): ShortArray {
        val total = SAMPLE_RATE * DURATION_MS / 1000
        val pip = SAMPLE_RATE * 180 / 1000
        val pause = SAMPLE_RATE * 90 / 1000
        val fade = SAMPLE_RATE / 100
        return ShortArray(total) { i ->
            val at = i % (pip + pause)
            if (at >= pip) return@ShortArray 0
            val envelope = min(1.0, min(at, pip - at).toDouble() / fade)
            (sin(2 * PI * 1480 * i / SAMPLE_RATE) * envelope * Short.MAX_VALUE * 0.9).toInt().toShort()
        }
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val DURATION_MS = 450
    }
}
