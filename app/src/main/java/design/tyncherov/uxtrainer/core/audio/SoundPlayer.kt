package design.tyncherov.uxtrainer.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundCue {
    CORRECT,
    WRONG,
    QUIZ_PASS,
    QUIZ_FAIL,
    LESSON_READ,
    STREAK_GOAL,
}

/** Procedural soft marimba/chime feedback using AudioTrack (zero bundled MP3s). */
object SoundPlayer {
    @Volatile
    var isEnabled: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun play(cue: SoundCue) {
        if (!isEnabled) return
        scope.launch {
            val notes = when (cue) {
                SoundCue.CORRECT -> listOf(587.33 to 90, 880.0 to 130)
                SoundCue.WRONG -> listOf(311.13 to 110, 261.63 to 150)
                SoundCue.QUIZ_PASS -> listOf(523.25 to 90, 659.25 to 90, 783.99 to 110, 1046.5 to 200)
                SoundCue.QUIZ_FAIL -> listOf(392.0 to 120, 349.23 to 120, 293.66 to 220)
                SoundCue.LESSON_READ -> listOf(659.25 to 85, 987.77 to 140)
                SoundCue.STREAK_GOAL -> listOf(523.25 to 80, 659.25 to 80, 783.99 to 80, 1046.5 to 180)
            }
            playSequence(notes)
        }
    }

    private fun playSequence(notes: List<Pair<Double, Int>>) {
        val sampleRate = 24_000
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val pcm = ShortArray(totalSamples)
        var offset = 0
        for ((freq, ms) in notes) {
            val len = (sampleRate * ms) / 1000
            for (i in 0 until len) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 14.0) * (1.0 - exp(-t * 220.0))
                val sample = (sin(2.0 * PI * freq * t) + 0.25 * sin(4.0 * PI * freq * t)) * env * 0.28
                pcm[offset + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            offset += len
        }

        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((totalSamples * 1000L / sampleRate) + 40L)
            track.stop()
            track.release()
        }
    }
}
