package com.kenpat.sprak.data.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Abstracts audio output for synthesized speech so the app can swap playback
 * implementations without changing the conversation logic.
 */
interface AudioPlaybackController {
    suspend fun play(audioBytes: ByteArray, fileExtension: String = "mp3")
    suspend fun stop()
}

/**
 * No-op playback implementation used in tests and preview-like contexts.
 */
class NoOpAudioPlaybackController : AudioPlaybackController {
    override suspend fun play(audioBytes: ByteArray, fileExtension: String) = Unit

    override suspend fun stop() = Unit
}

/**
 * Android MediaPlayer-backed playback controller for synthesized speech.
 */
class AndroidAudioPlaybackController(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : AudioPlaybackController {
    private var mediaPlayer: MediaPlayer? = null
    private var currentAudioFile: File? = null

    /**
     * Writes the synthesized bytes to a temporary file and plays them through
     * Android's media stack.
     */
    override suspend fun play(audioBytes: ByteArray, fileExtension: String) {
        withContext(dispatcher) {
            stopInternal()
            val audioFile = File.createTempFile("sprak-tts-", ".${fileExtension}", context.cacheDir)
            audioFile.writeBytes(audioBytes)
            if (!audioFile.exists() || audioFile.length() <= 0L) {
                throw IllegalStateException("Audio file write failed")
            }
            currentAudioFile = audioFile

            suspendCancellableCoroutine { continuation ->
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
                        currentAudioFile = null
                        if (continuation.isActive) {
                            continuation.resume(Unit)
                        }
                    }
                    setOnErrorListener { _, what, extra ->
                        releasePlayer()
                        audioFile.delete()
                        currentAudioFile = null
                        if (continuation.isActive) {
                            continuation.resumeWithException(IllegalStateException("Audio playback error ($what/$extra)"))
                        }
                        true
                    }
                    prepare()
                }
                continuation.invokeOnCancellation {
                    if (mediaPlayer == player) {
                        releasePlayer()
                    } else {
                        player.release()
                    }
                    audioFile.delete()
                    currentAudioFile = null
                }
                mediaPlayer = player
                player.start()
                if (!player.isPlaying && continuation.isActive) {
                    releasePlayer()
                    audioFile.delete()
                    currentAudioFile = null
                    continuation.resumeWithException(IllegalStateException("Audio playback did not start"))
                }
            }
        }
    }

    /**
     * Stops any active playback and releases temporary audio resources.
     */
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
