package com.example.tools

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

private const val TAG = "AudioRecorderHelper"

class AudioRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    fun startRecording(): Result<File> {
        return try {
            stopRecording()
            val dir = File(context.cacheDir, "recordings").apply { mkdirs() }
            val outFile = File(dir, "khutbah_rec_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outFile
            Result.success(outFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            Result.failure(e)
        }
    }

    fun stopRecording(): File? {
        val rec = recorder ?: return null
        return try {
            rec.stop()
            rec.release()
            recorder = null
            currentFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop recording cleanly", e)
            rec.release()
            recorder = null
            currentFile?.takeIf { it.exists() && it.length() > 0L }
        }
    }

    fun release() {
        recorder?.run {
            try {
                stop()
            } catch (_: Exception) {
            }
            release()
        }
        recorder = null
    }
}
