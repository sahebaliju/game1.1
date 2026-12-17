package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.engine.GameAudioListener
import com.example.game.model.GameSettings
import com.example.game.model.PowerUpType
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural PCM audio synthesizer & mixer with separate SFX & Music volume controls.
 */
class SoundEngine : GameAudioListener {
    private val sampleRate = 22050
    private val chunkSamples = 512

    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile private var soundEnabled = true
    @Volatile private var musicEnabled = true
    @Volatile private var sfxVolume = 0.85f
    @Volatile private var musicVolume = 0.70f
    @Volatile private var musicIntensity = 0.4f

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    private class Voice {
        var active = false
        var clip: FloatArray? = null
        var pos = 0
        var gain = 1f
    }

    private val voices = Array(16) { Voice() }
    private val voiceLock = Any()

    private val stepStoneClip: FloatArray
    private val stepWaterClip: FloatArray
    private val jumpClip: FloatArray
    private val landClip: FloatArray
    private val slideClip: FloatArray
    private val coinClips: Array<FloatArray>
    private val powerUpClip: FloatArray
    private val powerUpExpireClip: FloatArray
    private val shieldBreakClip: FloatArray
    private val stumbleClip: FloatArray
    private val roarClip: FloatArray
    private val menuClickClip: FloatArray
    private val gameOverClip: FloatArray

    init {
        stepStoneClip = synthStep(water = false)
        stepWaterClip = synthStep(water = true)
        jumpClip = synthJump()
        landClip = synthLanding()
        slideClip = synthSlide()
        val pentatonic = floatArrayOf(783.99f, 880.0f, 1046.50f, 1174.66f, 1318.51f, 1567.98f)
        coinClips = Array(pentatonic.size) { i -> synthCoin(pentatonic[i]) }
        powerUpClip = synthPowerUp()
        powerUpExpireClip = synthPowerUpExpire()
        shieldBreakClip = synthShieldBreak()
        stumbleClip = synthStumble()
        roarClip = synthRoar()
        menuClickClip = synthMenuClick()
        gameOverClip = synthGameOver()
    }

    fun applySettings(settings: GameSettings) {
        soundEnabled = settings.soundEnabled
        musicEnabled = settings.musicEnabled
        sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
        musicVolume = settings.musicVolume.coerceIn(0f, 1f)
    }

    fun setIntensity(inGameplay: Boolean) {
        musicIntensity = if (inGameplay) 1.0f else 0.42f
    }

    fun start() {
        if (running) return
        running = true
        paused = false
        audioThread = Thread({ runMixerLoop() }, "RelicAudioMixer").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun pause() {
        paused = true
        try {
            audioTrack?.pause()
        } catch (_: Exception) {
        }
    }

    fun resume() {
        paused = false
        try {
            audioTrack?.play()
        } catch (_: Exception) {
        }
    }

    fun release() {
        running = false
        try {
            audioThread?.join(350)
        } catch (_: InterruptedException) {
        }
        audioThread = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    private fun playClip(clip: FloatArray, gain: Float = 0.7f) {
        if (!soundEnabled || sfxVolume <= 0.01f || paused) return
        synchronized(voiceLock) {
            val slot = voices.firstOrNull { !it.active } ?: voices[0]
            slot.clip = clip
            slot.pos = 0
            slot.gain = gain
            slot.active = true
        }
    }

    override fun onFootstep(inWater: Boolean) {
        playClip(if (inWater) stepWaterClip else stepStoneClip, gain = 0.28f)
    }

    override fun onJump() = playClip(jumpClip, gain = 0.52f)

    override fun onLand() = playClip(landClip, gain = 0.44f)

    override fun onSlide() = playClip(slideClip, gain = 0.48f)

    override fun onCoinPickup(comboStep: Int) {
        val idx = (comboStep.coerceAtLeast(1) - 1) % coinClips.size
        playClip(coinClips[idx], gain = 0.58f)
    }

    override fun onPowerUpPickup(type: PowerUpType) = playClip(powerUpClip, gain = 0.72f)

    override fun onPowerUpExpire() = playClip(powerUpExpireClip, gain = 0.45f)

    override fun onShieldBreak() = playClip(shieldBreakClip, gain = 0.78f)

    override fun onStumble() = playClip(stumbleClip, gain = 0.80f)

    override fun onGuardianRoar() = playClip(roarClip, gain = 0.75f)

    override fun onGameOver() = playClip(gameOverClip, gain = 0.85f)

    fun onMenuClick() = playClip(menuClickClip, gain = 0.48f)

    private fun runMixerLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkSamples * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            return
        }
        audioTrack = track
        try {
            track.play()
        } catch (_: Exception) {
            return
        }

        val musicBuf = FloatArray(chunkSamples)
        val sfxBuf = FloatArray(chunkSamples)
        val outShort = ShortArray(chunkSamples)

        val stepDurationSamples = (sampleRate * 60f / 128f / 2f).toInt()
        var stepSampleCounter = 0
        var musicStep = 0
        var drumPhase = 0f
        var drumAmp = 0f
        var bassPhase = 0f
        var bassAmp = 0f
        var bassFreq = 73.42f
        var marimbaPhase = 0f
        var marimbaAmp = 0f
        var marimbaFreq = 293.66f
        var windFilter = 0f
        val rng = Random(42)

        val melody = floatArrayOf(
            293.66f, 349.23f, 440.00f, 392.00f,
            349.23f, 440.00f, 523.25f, 440.00f,
            293.66f, 329.63f, 392.00f, 440.00f,
            587.33f, 523.25f, 440.00f, 349.23f
        )

        while (running) {
            if (paused) {
                try {
                    Thread.sleep(40)
                } catch (_: InterruptedException) {
                }
                continue
            }

            musicBuf.fill(0f)
            sfxBuf.fill(0f)

            val playMusic = musicEnabled && musicVolume > 0.01f
            if (playMusic) {
                for (i in 0 until chunkSamples) {
                    if (stepSampleCounter == 0) {
                        val s = musicStep % 16
                        if (s % 4 == 0 || s == 6 || s == 14) {
                            drumPhase = 0f
                            drumAmp = if (s % 4 == 0) 0.24f else 0.14f
                        }
                        if (s % 2 == 0) {
                            bassAmp = 0.14f
                            bassFreq = when (s) {
                                in 0..7 -> 73.42f
                                in 8..11 -> 87.31f
                                else -> 82.41f
                            }
                        }
                        if (musicIntensity > 0.5f || s % 2 == 0) {
                            marimbaAmp = 0.11f * musicIntensity
                            marimbaFreq = melody[s]
                        }
                        musicStep++
                    }
                    stepSampleCounter++
                    if (stepSampleCounter >= stepDurationSamples) stepSampleCounter = 0

                    var mSample = 0f
                    if (drumAmp > 0.001f) {
                        val f = 52f + drumAmp * 320f
                        drumPhase += (2f * PI.toFloat() * f) / sampleRate
                        mSample += sin(drumPhase) * drumAmp
                        drumAmp *= 0.9985f
                    }
                    if (bassAmp > 0.001f) {
                        bassPhase += (2f * PI.toFloat() * bassFreq) / sampleRate
                        mSample += (sin(bassPhase) + 0.35f * sin(bassPhase * 2f)) * bassAmp
                        bassAmp *= 0.9993f
                    }
                    if (marimbaAmp > 0.001f) {
                        marimbaPhase += (2f * PI.toFloat() * marimbaFreq) / sampleRate
                        mSample += (sin(marimbaPhase) + 0.25f * sin(marimbaPhase * 3f)) * marimbaAmp
                        marimbaAmp *= 0.9990f
                    }
                    val white = rng.nextFloat() * 2f - 1f
                    windFilter = windFilter * 0.985f + white * 0.015f
                    mSample += windFilter * 0.16f

                    musicBuf[i] = mSample * 0.65f
                }
            }

            if (soundEnabled && sfxVolume > 0.01f) {
                synchronized(voiceLock) {
                    for (v in voices) {
                        if (!v.active) continue
                        val clip = v.clip ?: run {
                            v.active = false
                            continue
                        }
                        val len = clip.size
                        for (i in 0 until chunkSamples) {
                            if (v.pos >= len) {
                                v.active = false
                                break
                            }
                            sfxBuf[i] += clip[v.pos++] * v.gain
                        }
                    }
                }
            }

            val mVol = if (musicEnabled) musicVolume else 0f
            val sVol = if (soundEnabled) sfxVolume else 0f
            for (i in 0 until chunkSamples) {
                val mixed = (musicBuf[i] * mVol + sfxBuf[i] * sVol).coerceIn(-0.95f, 0.95f)
                outShort[i] = (mixed * 32767f).toInt().toShort()
            }

            try {
                track.write(outShort, 0, chunkSamples)
            } catch (_: Exception) {
                break
            }
        }
    }

    private fun synthStep(water: Boolean): FloatArray {
        val n = (sampleRate * 0.075f).toInt()
        val out = FloatArray(n)
        val rng = Random(if (water) 7 else 3)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * (if (water) 34f else 55f))
            val noise = rng.nextFloat() * 2f - 1f
            lp = lp * (if (water) 0.72f else 0.88f) + noise * (if (water) 0.28f else 0.12f)
            val thump = sin(2f * PI.toFloat() * (if (water) 240f else 110f) * t) * 0.4f
            out[i] = (lp + thump) * env * 0.7f
        }
        return out
    }

    private fun synthJump(): FloatArray {
        val n = (sampleRate * 0.18f).toInt()
        val out = FloatArray(n)
        var phase = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = 220f + t * 440f
            phase += (2f * PI.toFloat() * freq) / sampleRate
            val env = sin(t * PI.toFloat())
            out[i] = sin(phase) * env * 0.5f
        }
        return out
    }

    private fun synthLanding(): FloatArray {
        val n = (sampleRate * 0.13f).toInt()
        val out = FloatArray(n)
        val rng = Random(31)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 28f)
            val noise = rng.nextFloat() * 2f - 1f
            lp = lp * 0.84f + noise * 0.16f
            val sub = sin(2f * PI.toFloat() * (85f - t * 220f).coerceAtLeast(35f) * t)
            out[i] = (sub * 0.72f + lp * 0.45f) * env * 0.75f
        }
        return out
    }

    private fun synthSlide(): FloatArray {
        val n = (sampleRate * 0.26f).toInt()
        val out = FloatArray(n)
        val rng = Random(11)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = sin(t * PI.toFloat()) * (1f - t * 0.4f)
            val noise = rng.nextFloat() * 2f - 1f
            lp = lp * 0.80f + noise * 0.20f
            out[i] = lp * env * 0.85f
        }
        return out
    }

    private fun synthCoin(freq: Float): FloatArray {
        val n = (sampleRate * 0.19f).toInt()
        val out = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 16f)
            val tone = sin(2f * PI.toFloat() * freq * t) + 0.35f * sin(2f * PI.toFloat() * freq * 2.0f * t)
            out[i] = tone * env * 0.45f
        }
        return out
    }

    private fun synthPowerUp(): FloatArray {
        val n = (sampleRate * 0.42f).toInt()
        val out = FloatArray(n)
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val noteIdx = ((t / 0.42f) * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val f = notes[noteIdx]
            val env = exp(-((t % 0.105f) * 14f)) * (1f - t / 0.45f)
            out[i] = (sin(2f * PI.toFloat() * f * t) + 0.3f * sin(4f * PI.toFloat() * f * t)) * env * 0.55f
        }
        return out
    }

    private fun synthPowerUpExpire(): FloatArray {
        val n = (sampleRate * 0.24f).toInt()
        val out = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val f = 580f - t * 900f
            val env = exp(-t * 12f)
            out[i] = sin(2f * PI.toFloat() * f.coerceAtLeast(180f) * t) * env * 0.45f
        }
        return out
    }

    private fun synthShieldBreak(): FloatArray {
        val n = (sampleRate * 0.32f).toInt()
        val out = FloatArray(n)
        val rng = Random(19)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 11f)
            val shimmer = sin(2f * PI.toFloat() * 1480f * t) + sin(2f * PI.toFloat() * 1120f * t)
            val noise = (rng.nextFloat() * 2f - 1f) * 0.5f
            out[i] = (shimmer * 0.35f + noise) * env * 0.7f
        }
        return out
    }

    private fun synthStumble(): FloatArray {
        val n = (sampleRate * 0.25f).toInt()
        val out = FloatArray(n)
        val rng = Random(23)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 14f)
            val boom = sin(2f * PI.toFloat() * (95f - t * 180f).coerceAtLeast(35f) * t)
            val crunch = (rng.nextFloat() * 2f - 1f) * 0.4f
            out[i] = (boom * 0.75f + crunch) * env * 0.85f
        }
        return out
    }

    private fun synthRoar(): FloatArray {
        val n = (sampleRate * 0.48f).toInt()
        val out = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = sin((t / 0.48f) * PI.toFloat())
            val f = 82f - t * 35f
            val growl = sin(2f * PI.toFloat() * f * t) + 0.6f * sin(2f * PI.toFloat() * f * 1.5f * t) +
                0.4f * sin(2f * PI.toFloat() * 28f * t)
            out[i] = (growl * 0.45f).coerceIn(-0.9f, 0.9f) * env
        }
        return out
    }

    private fun synthMenuClick(): FloatArray {
        val n = (sampleRate * 0.055f).toInt()
        val out = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 68f)
            out[i] = (sin(2f * PI.toFloat() * 620f * t) + 0.4f * sin(2f * PI.toFloat() * 930f * t)) * env * 0.45f
        }
        return out
    }

    private fun synthGameOver(): FloatArray {
        val n = (sampleRate * 0.75f).toInt()
        val out = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 4.2f)
            val gong = sin(2f * PI.toFloat() * 110f * t) +
                0.65f * sin(2f * PI.toFloat() * 165f * t) +
                0.4f * sin(2f * PI.toFloat() * 247f * t)
            out[i] = gong * env * 0.45f
        }
        return out
    }
}
