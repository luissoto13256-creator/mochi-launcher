/*
 * Copyright 2026 Mochi Launcher Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package app.lawnchair.mochi.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.lawnchair.mochi.MochiPreferences
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesized low-frequency micro-sound bank for Mochi Launcher:
 * - Soft bubble **pop**
 * - Gentle warm bell **chime**
 *
 * Disabled by default (`default = false`) per specification and runs off the main thread.
 */
object MochiSoundManager {

    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor()

    private val popPcm: ShortArray by lazy { synthesizePop() }
    private val chimePcm: ShortArray by lazy { synthesizeChime() }

    fun playPop(context: Context, forcePreview: Boolean = false) {
        if (!forcePreview && !MochiPreferences.getInstance(context).soundEffectsEnabled.value) return
        playAsync(popPcm, volume = 0.35f)
    }

    fun playChime(context: Context, forcePreview: Boolean = false) {
        if (!forcePreview && !MochiPreferences.getInstance(context).soundEffectsEnabled.value) return
        playAsync(chimePcm, volume = 0.30f)
    }

    private fun playAsync(pcm: ShortArray, volume: Float) {
        executor.execute {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(volume)
                track.play()
                Thread.sleep((pcm.size * 1000L / SAMPLE_RATE) + 40L)
                track.release()
            }
        }
    }

    /** Low-frequency soft bubble pop (pitch sweep 220Hz -> 520Hz, 65ms). */
    private fun synthesizePop(): ShortArray {
        val count = (SAMPLE_RATE * 0.065).toInt()
        var phase = 0.0
        return ShortArray(count) { i ->
            val t = i.toFloat() / count
            val freq = 220.0 + 300.0 * t * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = sin(PI * t) * exp(-2.5 * t)
            (sin(phase) * env * Short.MAX_VALUE * 0.75).toInt().toShort()
        }
    }

    /** Soft low-harmonic bell chime (fundamental 523.25Hz C5 + octave whisper, 220ms). */
    private fun synthesizeChime(): ShortArray {
        val count = (SAMPLE_RATE * 0.22).toInt()
        return ShortArray(count) { i ->
            val sec = i.toDouble() / SAMPLE_RATE
            val env = (1.0 - exp(-90.0 * sec)) * exp(-12.0 * sec)
            val s = sin(2.0 * PI * 523.25 * sec) * 0.7 +
                sin(2.0 * PI * 783.99 * sec) * 0.25 +
                sin(2.0 * PI * 1046.5 * sec) * 0.05
            (s * env * Short.MAX_VALUE * 0.65).toInt().toShort()
        }
    }
}
