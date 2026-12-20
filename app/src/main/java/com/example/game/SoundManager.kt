package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reliable Android game audio engine using primary-mixer stereo AudioTrack (STREAM_MUSIC / USAGE_MEDIA)
 * for instant SFX playback and properly ordered MediaPlayer setup for looping background music.
 * Avoids SoundPool/AAudio fast-mixer silence on emulators and fixes MediaPlayer.setAudioAttributes order.
 */
class SoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val executor = Executors.newFixedThreadPool(4)
    private val pcmCache = ConcurrentHashMap<Int, ByteArray>()
    private val released = AtomicBoolean(false)

    private var musicPlayer: MediaPlayer? = null

    private val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false
        set(value) {
            field = value
            if (value) startMusic() else stopMusic()
        }

    init {
        // Pre-decode bundled WAV files off the main thread so playback is instant
        executor.execute {
            listOf(
                R.raw.sfx_tap,
                R.raw.sfx_dice,
                R.raw.sfx_step,
                R.raw.sfx_capture,
                R.raw.sfx_home,
                R.raw.sfx_win,
                R.raw.sfx_coin
            ).forEach { resId ->
                runCatching { loadStereoPcm(resId) }
                    .onFailure { Log.w(TAG, "Failed to preload resId=$resId", it) }
            }
        }
    }

    /** Returns true if the device media volume (STREAM_MUSIC) is currently muted or 0. */
    fun isMediaVolumeMuted(): Boolean {
        val am = audioManager ?: return false
        return am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
    }

    private fun loadStereoPcm(resId: Int): ByteArray? {
        pcmCache[resId]?.let { return it }
        val bytes = appContext.resources.openRawResource(resId).use { it.readBytes() }
        val pcm = wavToStereoPcm16(bytes) ?: return null
        pcmCache[resId] = pcm
        return pcm
    }

    /**
     * Parses a standard RIFF/WAVE 16-bit PCM file and outputs stereo interleaved 16-bit PCM bytes
     * so playback works cleanly on every phone speaker and emulator audio bridge.
     */
    private fun wavToStereoPcm16(wav: ByteArray): ByteArray? {
        if (wav.size < 44) return null
        val buf = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        if (wav[0].toInt().toChar() != 'R' || wav[1].toInt().toChar() != 'I' ||
            wav[2].toInt().toChar() != 'F' || wav[3].toInt().toChar() != 'F'
        ) {
            return null
        }
        var offset = 12
        var channels = 1
        var dataStart = -1
        var dataSize = 0
        while (offset + 8 <= wav.size) {
            val id = String(wav, offset, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(offset + 4)
            val payloadStart = offset + 8
            if (chunkSize < 0 || payloadStart + chunkSize > wav.size) break
            when (id) {
                "fmt " -> if (chunkSize >= 16) channels = buf.getShort(payloadStart + 2).toInt()
                "data" -> {
                    dataStart = payloadStart
                    dataSize = chunkSize
                    break
                }
            }
            offset = payloadStart + chunkSize + (chunkSize and 1)
        }
        if (dataStart < 0 || dataSize <= 0) return null
        return if (channels == 2) {
            wav.copyOfRange(dataStart, dataStart + dataSize)
        } else {
            // Duplicate mono 16-bit sample into L+R stereo frame
            val sampleCount = dataSize / 2
            val out = ByteArray(sampleCount * 4)
            var s = dataStart
            var d = 0
            for (i in 0 until sampleCount) {
                val lo = wav[s]
                val hi = wav[s + 1]
                out[d] = lo
                out[d + 1] = hi
                out[d + 2] = lo
                out[d + 3] = hi
                s += 2
                d += 4
            }
            out
        }
    }

    private fun requestFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(audioAttributes)
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        }
    }

    private fun playRaw(resId: Int, volume: Float = 1.0f, pitchMultiplier: Float = 1.0f) {
        if (!soundEnabled || released.get()) return
        executor.execute {
            if (released.get() || !soundEnabled) return@execute
            requestFocus()
            val pcm = runCatching { loadStereoPcm(resId) }.getOrNull()
            if (pcm == null || pcm.isEmpty()) {
                playMediaPlayerFallback(resId, volume)
                return@execute
            }
            val sampleRate = (BASE_SAMPLE_RATE * pitchMultiplier).toInt().coerceIn(22050, 64000)
            val channelMask = AudioFormat.CHANNEL_OUT_STEREO
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val minBuf = AudioTrack.getMinBufferSize(sampleRate, channelMask, encoding)
                .coerceAtLeast(8192)
            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(encoding)
                            .setSampleRate(sampleRate)
                            .setChannelMask(channelMask)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size.coerceAtMost(32768)))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()

                // Write in chunks so primary mixer streams smoothly across all Android versions
                var offset = 0
                val chunkSize = 8192
                while (offset < pcm.size && !released.get()) {
                    val len = minOf(chunkSize, pcm.size - offset)
                    val written = track.write(pcm, offset, len, AudioTrack.WRITE_BLOCKING)
                    if (written <= 0) break
                    offset += written
                }
                // Brief tail drain so the final pop isn't clipped before stop/release
                val durationMs = ((pcm.size / 4L) * 1000L) / sampleRate
                Thread.sleep(minOf(120L, maxOf(40L, durationMs / 2L)))
            } catch (e: Exception) {
                Log.w(TAG, "AudioTrack playback failed for resId=$resId", e)
                playMediaPlayerFallback(resId, volume)
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    /**
     * Proper MediaPlayer initialization: setAudioAttributes BEFORE setDataSource & prepare().
     */
    private fun playMediaPlayerFallback(resId: Int, volume: Float) {
        runCatching {
            val afd = appContext.resources.openRawResourceFd(resId) ?: return
            val mp = MediaPlayer()
            mp.setAudioAttributes(audioAttributes)
            afd.use {
                mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            mp.setVolume(volume, volume)
            mp.setOnCompletionListener { player -> runCatching { player.release() } }
            mp.setOnErrorListener { player, _, _ ->
                runCatching { player.release() }
                true
            }
            mp.prepare()
            mp.start()
        }.onFailure {
            Log.w(TAG, "MediaPlayer fallback failed for resId=$resId", it)
        }
    }

    fun playTap() {
        playRaw(R.raw.sfx_tap, volume = 0.95f)
    }

    fun playDiceRoll() {
        haptic(30L)
        playRaw(R.raw.sfx_dice, volume = 1.0f)
    }

    fun playStep(stepIndex: Int = 0) {
        if (stepIndex == 0) haptic(18L)
        val pitch = (1.0f + (stepIndex.coerceIn(0, 6) * 0.055f)).coerceAtMost(1.32f)
        playRaw(R.raw.sfx_step, volume = 1.0f, pitchMultiplier = pitch)
    }

    fun playCapture() {
        haptic(90L)
        playRaw(R.raw.sfx_capture, volume = 1.0f)
    }

    fun playHome() {
        haptic(70L)
        playRaw(R.raw.sfx_home, volume = 1.0f)
    }

    fun playWinFanfare() {
        haptic(140L)
        playRaw(R.raw.sfx_win, volume = 1.0f)
    }

    fun playCoinReward() {
        playRaw(R.raw.sfx_coin, volume = 1.0f)
    }

    private fun startMusic() {
        if (released.get()) return
        runCatching {
            val existing = musicPlayer
            if (existing != null) {
                if (!existing.isPlaying) existing.start()
                return
            }
            val afd = appContext.resources.openRawResourceFd(R.raw.bgm_royal_loop) ?: return
            val player = MediaPlayer()
            player.setAudioAttributes(audioAttributes)
            afd.use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.isLooping = true
            player.setVolume(0.32f, 0.32f)
            player.prepare()
            player.start()
            musicPlayer = player
        }.onFailure {
            Log.w(TAG, "Failed to start background music", it)
        }
    }

    fun stopMusic() {
        runCatching {
            musicPlayer?.let {
                if (it.isPlaying) it.pause()
            }
        }
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        runCatching {
            musicPlayer?.stop()
            musicPlayer?.release()
        }
        musicPlayer = null
        executor.shutdownNow()
    }

    private fun haptic(ms: Long) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        }
    }

    companion object {
        private const val TAG = "SoundManager"
        private const val BASE_SAMPLE_RATE = 44100
    }
}
