package com.kenpat.sprak.data.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

interface AudioPlaybackController {
    suspend fun play(audioBytes: ByteArray, fileExtension: String = "mp3")
    suspend fun stop()
}

class NoOpAudioPlaybackController : AudioPlaybackController {
    override suspend fun play(audioBytes: ByteArray, fileExtension: String) = Unit

    override suspend fun stop() = Unit
}

class AndroidAudioPlaybackController(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : AudioPlaybackController {
    private var mediaPlayer: MediaPlayer? = null
    private var currentAudioFile: File? = null

    override suspend fun play(audioBytes: ByteArray, fileExtension: String) {
        withContext(dispatcher) {
            stopInternal()
            val audioFile = File.createTempFile("sprak-tts-", ".${fileExtension}", context.cacheDir)
            audioFile.writeBytes(audioBytes)
            if (!audioFile.exists() || audioFile.length() <= 0L) {
                throw IllegalStateException("Audio file write failed")
            }
            currentAudioFile = audioFile

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setVolume(1f, 1f)
                setDataSource(audioFile.absolutePath)
                setOnCompletionListener {
                    releasePlayer()
                    audioFile.delete()
                }
                setOnErrorListener { _, what, extra ->
                    releasePlayer()
                    audioFile.delete()
                    throw IllegalStateException("Audio playback error ($what/$extra)")
                }
                prepare()
                start()
            }
            mediaPlayer = player
            if (!player.isPlaying) {
                throw IllegalStateException("Audio playback did not start")
            }
        }
    }

    override suspend fun stop() {
        withContext(dispatcher) {
            stopInternal()
        }
    }

    private fun stopInternal() {
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
        }
        releasePlayer()
        currentAudioFile?.delete()
        currentAudioFile = null
    }

    private fun releasePlayer() {
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
