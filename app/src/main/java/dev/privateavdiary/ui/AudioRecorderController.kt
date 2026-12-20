package dev.privateavdiary.ui

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import java.io.File
import java.util.UUID

@Suppress("DEPRECATION")
class AudioRecorderController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun start() {
        check(recorder == null) { "錄音已開始" }
        val file = File(context.cacheDir, "voice-${UUID.randomUUID()}.m4a")
        outputFile = file
        recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
    }

    fun stop(): Uri {
        val active = requireNotNull(recorder) { "尚未開始錄音" }
        try {
            active.stop()
        } finally {
            active.reset()
            active.release()
            recorder = null
        }
        return Uri.fromFile(requireNotNull(outputFile))
    }

    fun cancel() {
        val active = recorder
        if (active != null) {
            runCatching { active.stop() }.getOrDefault(Unit)
            active.reset()
            active.release()
            outputFile?.delete()
        }
        recorder = null
        outputFile = null
    }
}
