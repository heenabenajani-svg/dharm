package com.example.utils

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import kotlin.random.Random

class VoiceRecorderPlayer(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentOutputFile: File? = null
    private var isRealRecording = false

    fun startRecording(hasAudioPermission: Boolean): Boolean {
        stopRecording()
        val file = File(context.cacheDir, "pulsedev_voice_${System.currentTimeMillis()}.m4a")
        currentOutputFile = file
        if (!hasAudioPermission) {
            isRealRecording = false
            return false
        }

        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96000)
            mr.setAudioSamplingRate(44100)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            isRealRecording = true
            true
        } catch (_: Exception) {
            isRealRecording = false
            recorder = null
            false
        }
    }

    fun getAmplitudeNormalized(): Float {
        return if (isRealRecording && recorder != null) {
            try {
                val maxAmp = recorder?.maxAmplitude ?: 0
                (maxAmp / 18000f).coerceIn(0.15f, 1f)
            } catch (_: Exception) {
                Random.nextFloat() * 0.6f + 0.25f
            }
        } else {
            Random.nextFloat() * 0.7f + 0.2f
        }
    }

    fun stopRecording(): String? {
        val path = if (isRealRecording) currentOutputFile?.absolutePath else null
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            try {
                recorder?.release()
            } catch (_: Exception) {
            }
            recorder = null
            isRealRecording = false
        }
        return if (path != null && File(path).exists() && File(path).length() > 0L) path else null
    }

    fun cancelRecording() {
        val path = stopRecording()
        if (path != null) {
            File(path).delete()
        }
        currentOutputFile?.delete()
        currentOutputFile = null
    }

    fun playAudioFile(path: String?, speed: Float = 1.0f, onComplete: () -> Unit): Boolean {
        stopPlayback()
        if (path == null || !File(path).exists()) return false
        return try {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                    runCatching {
                        playbackParams = playbackParams.setSpeed(speed.coerceIn(0.5f, 2.5f))
                    }
                }
                setOnCompletionListener {
                    onComplete()
                }
                start()
            }
            player = mp
            true
        } catch (_: Exception) {
            false
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val mp = player ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val wasPlaying = mp.isPlaying
                mp.playbackParams = mp.playbackParams.setSpeed(speed.coerceIn(0.5f, 2.5f))
                if (!wasPlaying) mp.pause()
            }
        }
    }

    fun stopPlayback() {
        try {
            player?.stop()
        } catch (_: Exception) {
        } finally {
            try {
                player?.release()
            } catch (_: Exception) {
            }
            player = null
        }
    }
}
