package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import java.util.EnumMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectPlayer(context: Context) {
    private val appContext: Context = context.applicationContext

    @Volatile
    var muted: Boolean = false
        set(value) {
            field = value
            onMuteChanged(value)
        }

    private val lock = Any()
    private val executor = Executors.newFixedThreadPool(4)
    private val clipCache: Map<SoundCue, ShortArray> = buildClipCache()

    private var bgmPlayer: MediaPlayer? = null
    private var spinLoopPlayer: MediaPlayer? = null
    private var winPlayer: MediaPlayer? = null
    private var payoutPlayer: MediaPlayer? = null
    private var inForeground: Boolean = false
    private var isDuckingBgm: Boolean = false
    private var spinLoopActive: Boolean = false

    fun onForegroundChanged(foreground: Boolean) {
        synchronized(lock) {
            inForeground = foreground
            if (foreground) {
                if (!muted) {
                    startOrResumeBgmLocked()
                    if (spinLoopActive) {
                        startSpinLoopLocked()
                    }
                }
            } else {
                pauseBgmLocked()
                stopSpinLoopLocked()
                stopWinClipLocked()
                stopPayoutClipLocked()
            }
        }
    }

    fun playClick() = playCue(SoundCue.Click)
    fun playSpinStart() {
        synchronized(lock) {
            stopWinClipLocked()
            stopPayoutClipLocked()
        }
        playCue(SoundCue.SpinStart)
    }

    fun startSpinLoop() {
        synchronized(lock) {
            stopWinClipLocked()
            stopPayoutClipLocked()
            spinLoopActive = true
            if (!muted && inForeground) {
                startSpinLoopLocked()
            }
        }
    }

    fun stopSpinLoop() {
        synchronized(lock) {
            spinLoopActive = false
            stopSpinLoopLocked()
        }
    }

    fun isSpinLoopPlaying(): Boolean = synchronized(lock) {
        spinLoopActive && spinLoopPlayer != null
    }

    fun playReelTick() {
        if (isSpinLoopPlaying()) return
        playCue(SoundCue.ReelTick)
    }

    fun playColumnStop(columnIndex: Int) {
        val cue = when (columnIndex) {
            0 -> SoundCue.StopCol0
            1 -> SoundCue.StopCol1
            else -> SoundCue.StopCol2
        }
        playCue(cue)
    }

    fun playBrakeAll() = playCue(SoundCue.BrakeAll)

    fun playError() = playCue(SoundCue.Error)
    fun playBalanceCredited() = playPayoutAsset(ASSET_BALANCE_CREDITED)
    fun playSingleLineWin() = playWinAsset(ASSET_WIN_SINGLE_LINE, fallback = SoundCue.SmallWin)
    fun playMultiLineWin() = playWinAsset(ASSET_WIN_MULTI_LINE, fallback = SoundCue.BigWin)
    fun playSmallWin() = playSingleLineWin()
    fun playBigWin() = playMultiLineWin()
    fun playBonus() = playCue(SoundCue.Bonus)
    fun playTripleTigerMultiplier() = playCue(SoundCue.TripleTigerMultiplier)

    fun release() {
        synchronized(lock) {
            inForeground = false
            spinLoopActive = false
            stopSpinLoopLocked()
            stopWinClipLocked()
            stopPayoutClipLocked()
            releaseBgmLocked()
        }
        executor.shutdownNow()
    }

    private fun onMuteChanged(isMuted: Boolean) {
        synchronized(lock) {
            if (isMuted) {
                pauseBgmLocked()
                stopSpinLoopLocked()
                stopWinClipLocked()
                stopPayoutClipLocked()
            } else if (inForeground) {
                startOrResumeBgmLocked()
                if (spinLoopActive) {
                    startSpinLoopLocked()
                }
            }
        }
    }

    private fun startOrResumeBgmLocked() {
        runCatching {
            val player = bgmPlayer ?: createMediaPlayerFromAsset(
                assetName = ASSET_BGM,
                contentType = AudioAttributes.CONTENT_TYPE_MUSIC,
                looping = true
            )?.also { bgmPlayer = it } ?: return

            val volume = if (isDuckingBgm) BGM_DUCKED_VOLUME else BGM_NORMAL_VOLUME
            player.setVolume(volume, volume)
            if (!player.isPlaying) {
                player.start()
            }
        }
    }

    private fun pauseBgmLocked() {
        runCatching {
            bgmPlayer?.let { player ->
                if (player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    private fun releaseBgmLocked() {
        runCatching {
            bgmPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        }
        bgmPlayer = null
        isDuckingBgm = false
    }

    private fun updateBgmDuckingLocked() {
        val shouldDuck = spinLoopPlayer != null || winPlayer != null || payoutPlayer != null
        isDuckingBgm = shouldDuck
        val volume = if (shouldDuck) BGM_DUCKED_VOLUME else BGM_NORMAL_VOLUME
        runCatching {
            bgmPlayer?.setVolume(volume, volume)
        }
    }

    private fun startSpinLoopLocked() {
        stopSpinLoopLocked()
        val player = createMediaPlayerFromAsset(
            assetName = ASSET_SPIN_LOOP,
            contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION,
            looping = false
        ) ?: return

        val startPositionMs = if (player.duration > SPIN_LOOP_START_MS) {
            SPIN_LOOP_START_MS
        } else {
            0
        }

        spinLoopPlayer = player
        player.setVolume(SPIN_LOOP_VOLUME, SPIN_LOOP_VOLUME)
        player.setOnCompletionListener { completed ->
            synchronized(lock) {
                if (spinLoopPlayer === completed && spinLoopActive && !muted && inForeground) {
                    runCatching {
                        completed.seekTo(startPositionMs)
                        completed.start()
                    }.onFailure {
                        stopSpinLoopLocked()
                    }
                }
            }
        }
        player.setOnErrorListener { failed, _, _ ->
            synchronized(lock) {
                if (spinLoopPlayer === failed) {
                    spinLoopPlayer = null
                    updateBgmDuckingLocked()
                }
                runCatching { failed.release() }
            }
            true
        }
        runCatching {
            if (startPositionMs > 0) {
                player.seekTo(startPositionMs)
            }
            player.start()
            updateBgmDuckingLocked()
        }.onFailure {
            stopSpinLoopLocked()
        }
    }

    private fun stopSpinLoopLocked() {
        val current = spinLoopPlayer
        spinLoopPlayer = null
        if (current != null) {
            runCatching {
                current.setOnCompletionListener(null)
                current.setOnErrorListener(null)
                if (current.isPlaying) {
                    current.stop()
                }
                current.release()
            }
        }
        updateBgmDuckingLocked()
    }

    private fun playPayoutAsset(assetName: String) {
        if (muted) return
        synchronized(lock) {
            if (muted || !inForeground) return
            stopPayoutClipLocked()
            val player = createMediaPlayerFromAsset(
                assetName = assetName,
                contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION,
                looping = false
            ) ?: return

            payoutPlayer = player
            updateBgmDuckingLocked()
            player.setVolume(PAYOUT_CLIP_VOLUME, PAYOUT_CLIP_VOLUME)
            player.setOnCompletionListener { completed ->
                synchronized(lock) {
                    if (payoutPlayer === completed) {
                        payoutPlayer = null
                        updateBgmDuckingLocked()
                    }
                    runCatching { completed.release() }
                }
            }
            player.setOnErrorListener { failed, _, _ ->
                synchronized(lock) {
                    if (payoutPlayer === failed) {
                        payoutPlayer = null
                        updateBgmDuckingLocked()
                    }
                    runCatching { failed.release() }
                }
                true
            }
            runCatching {
                player.start()
            }.onFailure {
                stopPayoutClipLocked()
            }
        }
    }

    private fun stopPayoutClipLocked() {
        val current = payoutPlayer
        payoutPlayer = null
        if (current != null) {
            runCatching {
                current.setOnCompletionListener(null)
                current.setOnErrorListener(null)
                if (current.isPlaying) {
                    current.stop()
                }
                current.release()
            }
        }
        updateBgmDuckingLocked()
    }

    private fun playWinAsset(assetName: String, fallback: SoundCue) {
        if (muted) return
        val started = synchronized(lock) {
            if (muted) return
            stopWinClipLocked()
            val player = createMediaPlayerFromAsset(
                assetName = assetName,
                contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION,
                looping = false
            ) ?: return@synchronized false

            winPlayer = player
            updateBgmDuckingLocked()
            player.setVolume(WIN_CLIP_VOLUME, WIN_CLIP_VOLUME)
            player.setOnCompletionListener { completed ->
                synchronized(lock) {
                    if (winPlayer === completed) {
                        winPlayer = null
                        updateBgmDuckingLocked()
                    }
                    runCatching { completed.release() }
                }
            }
            player.setOnErrorListener { failed, _, _ ->
                synchronized(lock) {
                    if (winPlayer === failed) {
                        winPlayer = null
                        updateBgmDuckingLocked()
                    }
                    runCatching { failed.release() }
                }
                true
            }
            runCatching {
                player.start()
                true
            }.getOrElse {
                stopWinClipLocked()
                false
            }
        }
        if (!started) {
            playCue(fallback)
        }
    }

    private fun stopWinClipLocked() {
        val current = winPlayer
        winPlayer = null
        if (current != null) {
            runCatching {
                current.setOnCompletionListener(null)
                current.setOnErrorListener(null)
                if (current.isPlaying) {
                    current.stop()
                }
                current.release()
            }
        }
        updateBgmDuckingLocked()
    }

    private fun createMediaPlayerFromAsset(
        assetName: String,
        contentType: Int,
        looping: Boolean
    ): MediaPlayer? = runCatching {
        val player = MediaPlayer()
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(contentType)
                .build()
        )
        appContext.assets.openFd(assetName).use { afd ->
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        }
        player.isLooping = looping
        player.prepare()
        player
    }.getOrNull()

    private fun playCue(cue: SoundCue) {
        if (muted) return
        val pcm = clipCache[cue] ?: return
        if (pcm.isEmpty()) return

        executor.execute {
            if (muted) return@execute
            runCatching {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferBytes = maxOf(minBuf, pcm.size * 2)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
                Thread.sleep(durationMs + 35L)
                track.stop()
                track.release()
            }
        }
    }

    private fun buildClipCache(): Map<SoundCue, ShortArray> {
        val map = EnumMap<SoundCue, ShortArray>(SoundCue::class.java)
        map[SoundCue.Click] = synthesizeSteps(
            listOf(ToneStep(840.0, 36, 0.28, decayRate = 8.0))
        )
        map[SoundCue.SpinStart] = synthesizeSweep(
            startHz = 260.0,
            endHz = 780.0,
            durationMs = 190,
            volume = 0.26
        )
        map[SoundCue.ReelTick] = synthesizeSteps(
            listOf(ToneStep(560.0, 22, 0.16, decayRate = 12.0))
        )
        map[SoundCue.StopCol0] = synthesizeStopThud(lowHz = 185.0, popHz = 520.0)
        map[SoundCue.StopCol1] = synthesizeStopThud(lowHz = 205.0, popHz = 620.0)
        map[SoundCue.StopCol2] = synthesizeStopThud(lowHz = 230.0, popHz = 740.0)
        map[SoundCue.BrakeAll] = synthesizeStopThud(lowHz = 150.0, popHz = 860.0)
        map[SoundCue.Error] = synthesizeSteps(
            listOf(
                ToneStep(220.0, 85, 0.28, decayRate = 4.0),
                ToneStep(165.0, 140, 0.28, decayRate = 3.5)
            )
        )
        map[SoundCue.SmallWin] = synthesizeSteps(
            listOf(
                ToneStep(523.25, 75, 0.28, harmonic = 0.35),
                ToneStep(659.25, 75, 0.30, harmonic = 0.35),
                ToneStep(783.99, 85, 0.32, harmonic = 0.40),
                ToneStep(1046.50, 190, 0.34, decayRate = 2.6, harmonic = 0.45)
            )
        )
        map[SoundCue.BigWin] = synthesizeSteps(
            listOf(
                ToneStep(523.25, 70, 0.30, harmonic = 0.40),
                ToneStep(659.25, 70, 0.32, harmonic = 0.40),
                ToneStep(783.99, 70, 0.34, harmonic = 0.45),
                ToneStep(1046.50, 90, 0.36, harmonic = 0.45),
                ToneStep(1318.51, 95, 0.38, harmonic = 0.50),
                ToneStep(1567.98, 250, 0.40, decayRate = 2.2, harmonic = 0.50)
            )
        )
        map[SoundCue.Bonus] = synthesizeSteps(
            listOf(
                ToneStep(587.33, 75, 0.32, harmonic = 0.45),
                ToneStep(739.99, 75, 0.34, harmonic = 0.45),
                ToneStep(880.00, 80, 0.36, harmonic = 0.45),
                ToneStep(1174.66, 95, 0.38, harmonic = 0.50),
                ToneStep(1479.98, 260, 0.40, decayRate = 2.1, harmonic = 0.50)
            )
        )
        map[SoundCue.TripleTigerMultiplier] = synthesizeSteps(
            listOf(
                ToneStep(523.25, 65, 0.34, harmonic = 0.48),
                ToneStep(659.25, 65, 0.36, harmonic = 0.48),
                ToneStep(783.99, 70, 0.38, harmonic = 0.50),
                ToneStep(1046.50, 80, 0.40, harmonic = 0.52),
                ToneStep(1318.51, 90, 0.42, harmonic = 0.55),
                ToneStep(1567.98, 100, 0.44, harmonic = 0.55),
                ToneStep(2093.00, 320, 0.45, decayRate = 1.9, harmonic = 0.55)
            )
        )
        return map
    }

    private fun synthesizeSteps(steps: List<ToneStep>): ShortArray {
        val totalSamples = steps.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }
        val output = ShortArray(totalSamples)
        var cursor = 0
        for (step in steps) {
            val count = (SAMPLE_RATE * step.durationMs) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / count.coerceAtLeast(1)
                val attack = (i / (SAMPLE_RATE * 0.006)).coerceAtMost(1.0)
                val decay = exp(-step.decayRate * progress)
                val wave = sin(2.0 * PI * step.frequencyHz * t) +
                    step.harmonic * sin(4.0 * PI * step.frequencyHz * t) +
                    (step.harmonic * 0.4) * sin(6.0 * PI * step.frequencyHz * t)
                val normalized = wave / (1.0 + step.harmonic * 1.4)
                val sample = (normalized * step.volume * attack * decay * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
                output[cursor + i] = sample
            }
            cursor += count
        }
        return output
    }

    private fun synthesizeSweep(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val output = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count.coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.012)).coerceAtMost(1.0)
            val release = exp(-2.8 * progress)
            val wave = sin(phase) + 0.3 * sin(2.0 * phase)
            output[i] = ((wave / 1.3) * volume * attack * release * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return output
    }

    private fun synthesizeStopThud(lowHz: Double, popHz: Double): ShortArray {
        val count = (SAMPLE_RATE * 80) / 1000
        val output = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count.coerceAtLeast(1)
            val attack = (i / (SAMPLE_RATE * 0.004)).coerceAtMost(1.0)
            val lowBody = sin(2.0 * PI * lowHz * t) * exp(-7.5 * progress)
            val crispPop = sin(2.0 * PI * popHz * t) * exp(-14.0 * progress)
            val mix = (0.72 * lowBody + 0.38 * crispPop) * 0.38 * attack
            output[i] = (mix * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return output
    }

    private enum class SoundCue {
        Click,
        SpinStart,
        ReelTick,
        StopCol0,
        StopCol1,
        StopCol2,
        BrakeAll,
        Error,
        SmallWin,
        BigWin,
        Bonus,
        TripleTigerMultiplier
    }

    private data class ToneStep(
        val frequencyHz: Double,
        val durationMs: Int,
        val volume: Double,
        val decayRate: Double = 3.6,
        val harmonic: Double = 0.25
    )

    companion object {
        private const val SAMPLE_RATE = 22050
        private const val ASSET_BGM = "musicajogo.mp3"
        private const val ASSET_SPIN_LOOP = "jogorodando.mp3"
        private const val ASSET_BALANCE_CREDITED = "somganholinha.mp3"
        private const val ASSET_WIN_SINGLE_LINE = "somganhoumalinha.mp3"
        private const val ASSET_WIN_MULTI_LINE = "somganhomaisumalinha.mp3"
        private const val BGM_NORMAL_VOLUME = 0.42f
        private const val BGM_DUCKED_VOLUME = 0.16f
        private const val SPIN_LOOP_VOLUME = 0.88f
        private const val SPIN_LOOP_START_MS = 6_000
        private const val WIN_CLIP_VOLUME = 1.0f
        private const val PAYOUT_CLIP_VOLUME = 1.0f
    }
}
