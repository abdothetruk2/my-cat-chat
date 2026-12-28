package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext
import kotlin.math.sqrt

/**
 * Streams real microphone RMS voice amplitude (0f..1f) using Android's AudioRecord
 * whenever the user is unmuted on a voice room mic seat and RECORD_AUDIO is granted.
 */
object VoiceMicMonitor {
    private const val TAG = "VoiceMicMonitor"
    private const val SAMPLE_RATE = 16000

    @SuppressLint("MissingPermission")
    fun observeVoiceLevel(): Flow<Float> = flow {
        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer <= 0) {
            emit(0f)
            return@flow
        }

        val bufferSize = minBuffer.coerceAtLeast(2048)
        var recorder: AudioRecord? = null
        try {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                emit(0f)
                return@flow
            }

            recorder.startRecording()
            val samples = ShortArray(bufferSize / 2)
            while (coroutineContext.isActive) {
                val read = recorder.read(samples, 0, samples.size)
                if (read > 0) {
                    var sumSquares = 0.0
                    for (i in 0 until read) {
                        val s = samples[i].toDouble()
                        sumSquares += s * s
                    }
                    val rms = sqrt(sumSquares / read)
                    val normalized = (rms / 6000.0).toFloat().coerceIn(0f, 1f)
                    emit(normalized)
                } else {
                    emit(0f)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Log.w(TAG, "RECORD_AUDIO permission missing while monitoring mic", e)
            emit(0f)
        } catch (e: Exception) {
            Log.w(TAG, "AudioRecord unavailable on device: ${e.message}")
            emit(0f)
        } finally {
            try {
                recorder?.stop()
            } catch (_: Exception) {
            }
            try {
                recorder?.release()
            } catch (_: Exception) {
            }
        }
    }.flowOn(Dispatchers.IO)
}
