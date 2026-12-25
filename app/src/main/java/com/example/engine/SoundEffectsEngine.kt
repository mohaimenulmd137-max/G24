package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AmbientSoundMood
import com.example.model.AnimationScene
import com.example.model.LaunchPattern
import com.example.model.SceneType
import com.example.model.SfxStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * 100% Offline Procedural Sound VFX Synthesizer & Real-Time AudioTrack Sync Engine.
 * Generates crisp map-action audio (missile launches, detonation booms, jet flybys,
 * tank treads, submarine sonar pings, satellite radar scans, border trace hums,
 * camera whooshes, and counter ticks) shared identically between live preview and MP4 export.
 */
class SoundEffectsEngine {

    enum class SfxType {
        WHOOSH_CAMERA,
        BORDER_TRACE,
        MISSILE_LAUNCH,
        EXPLOSION_BLAST,
        JET_FLYBY,
        TANK_RUMBLE,
        SUBMARINE_SONAR,
        SATELLITE_SCAN,
        ARMY_MARCH_STEP,
        CALLOUT_POP,
        COUNTER_TICK
    }

    data class SfxEvent(
        val timeMs: Long,
        val durationMs: Long,
        val type: SfxType,
        val volume: Float,
        val pitchSeed: Int = 0
    )

    data class MissileSchedule(
        val index: Int,
        val launchTimeMs: Long,
        val impactTimeMs: Long,
        val startDelayNorm: Float,
        val flightWindowNorm: Float
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var cachedEvents: List<SfxEvent> = emptyList()

    @Volatile
    private var cachedAmbientMood: AmbientSoundMood = AmbientSoundMood.NONE

    @Volatile
    private var totalDurationMs: Long = 1_000L

    @Volatile
    private var currentSampleCursor: Long = 0L

    @Volatile
    private var isPlaying: Boolean = false

    fun updateProject(project: VideoProject) {
        totalDurationMs = project.totalDurationMs.coerceAtLeast(1_000L)
        cachedEvents = buildTimelineSfxEvents(project)
        cachedAmbientMood = project.ambientSoundMood
    }

    fun start(project: VideoProject, positionMs: Long) {
        updateProject(project)
        val totalSamples = ((totalDurationMs / 1000.0) * SAMPLE_RATE).toLong().coerceAtLeast(1L)
        currentSampleCursor = ((positionMs.coerceAtLeast(0L) / 1000.0) * SAMPLE_RATE).toLong() % totalSamples
        if (isPlaying && playbackJob?.isActive == true) return
        isPlaying = true

        playbackJob?.cancel()
        playbackJob = scope.launch {
            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(CHUNK_SAMPLES * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track?.release() }
                isPlaying = false
                return@launch
            }

            audioTrack = track
            runCatching { track.play() }

            val chunk = ShortArray(CHUNK_SAMPLES)
            try {
                while (isActive && isPlaying) {
                    val events = cachedEvents
                    val durMs = totalDurationMs
                    val durSamples = ((durMs / 1000.0) * SAMPLE_RATE).toLong().coerceAtLeast(SAMPLE_RATE.toLong())
                    val startSample = currentSampleCursor
                    renderSfxPcmWindow(
                        events = events,
                        startSample = startSample,
                        outBuffer = chunk,
                        sampleRate = SAMPLE_RATE,
                        loopDurationSamples = durSamples,
                        ambientMood = cachedAmbientMood
                    )
                    currentSampleCursor = (startSample + CHUNK_SAMPLES) % durSamples
                    val written = track.write(chunk, 0, chunk.size, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                }
                if (audioTrack === track) audioTrack = null
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val durSamples = ((totalDurationMs / 1000.0) * SAMPLE_RATE).toLong().coerceAtLeast(1L)
        currentSampleCursor = ((positionMs.coerceAtLeast(0L) / 1000.0) * SAMPLE_RATE).toLong() % durSamples
    }

    fun pause() {
        isPlaying = false
        playbackJob?.cancel()
        playbackJob = null
    }

    fun stopAndRelease() {
        pause()
        runCatching { audioTrack?.release() }
        audioTrack = null
    }

    companion object {
        const val SAMPLE_RATE = 44100
        private const val CHUNK_SAMPLES = 1024

        /**
         * Shared action progress helper used identically by both MapCanvasRenderer and SoundEffectsEngine
         * so manual timing sliders control both animations and SFX with zero drift.
         */
        fun computeActionWindowProgress(
            rawProgress: Float,
            actionStartFraction: Float,
            actionEndFraction: Float
        ): Float {
            val start = actionStartFraction.coerceIn(0f, 0.88f)
            val end = actionEndFraction.coerceIn((start + 0.08f).coerceAtMost(1f), 1.0f)
            return ((rawProgress - start) / (end - start).coerceAtLeast(0.08f)).coerceIn(0f, 1f)
        }

        /**
         * Shared per-missile launch delay fraction inside [0.0..0.85] used identically
         * by both MapCanvasRenderer and SoundEffectsEngine.
         */
        fun computeMissileLaunchDelay(
            scene: AnimationScene,
            index: Int,
            count: Int
        ): Float {
            val custom = scene.missileCustomLaunchFractions.getOrNull(index)
            if (custom != null) return custom.coerceIn(0f, 0.85f)
            return when (scene.launchPattern) {
                LaunchPattern.SIMULTANEOUS -> (index % 3) * 0.015f
                LaunchPattern.SEQUENTIAL -> if (count <= 1) 0f else (index.toFloat() / (count - 1)) * 0.36f
                LaunchPattern.SINGLE -> 0f
            }
        }

        /**
         * Computes deterministic launch and impact timestamps for each missile in a wave.
         */
        fun computeMissileSchedules(
            scene: AnimationScene,
            sceneStartMs: Long
        ): List<MissileSchedule> {
            val count = scene.missileCount.coerceIn(1, 30)
            val startFrac = scene.actionStartFraction.coerceIn(0f, 0.88f)
            val endFrac = scene.actionEndFraction.coerceIn((startFrac + 0.08f).coerceAtMost(1f), 1.0f)
            val timingBaseMs = if (scene.actionFullClipTiming) {
                scene.durationMs.coerceAtLeast(300L)
            } else {
                scene.transitionMs.coerceIn(300L, scene.durationMs)
            }
            val winStartMs = sceneStartMs + (timingBaseMs * startFrac).toLong()
            val winSpanMs = (timingBaseMs * (endFrac - startFrac)).toLong().coerceAtLeast(250L)
            val speedMult = scene.actionSpeed.multiplier.coerceAtLeast(0.25f)

            return (0 until count).map { k ->
                val startDelay = computeMissileLaunchDelay(scene, k, count)
                val flightWindow = (0.76f - startDelay * 0.35f).coerceIn(0.28f, 0.76f)
                // speedScaled == startDelay  =>  winT = startDelay / speedMult
                val launchWinT = (startDelay / speedMult).coerceIn(0f, 1f)
                // localProg == flightWindow => speedScaled = startDelay + flightWindow * (1 - startDelay)
                val impactSpeedScaled = (startDelay + flightWindow * (1f - startDelay).coerceAtLeast(0.15f)).coerceIn(0f, 1f)
                val impactWinT = (impactSpeedScaled / speedMult).coerceIn(launchWinT, 1f)
                MissileSchedule(
                    index = k,
                    launchTimeMs = winStartMs + (winSpanMs * launchWinT).toLong(),
                    impactTimeMs = winStartMs + (winSpanMs * impactWinT).toLong(),
                    startDelayNorm = startDelay,
                    flightWindowNorm = flightWindow
                )
            }
        }

        /**
         * Extracts deterministic chronological SFX events for the entire video timeline.
         */
        fun buildTimelineSfxEvents(project: VideoProject): List<SfxEvent> {
            if (!project.sfxEnabled || project.sfxVolume <= 0.01f) return emptyList()
            val events = mutableListOf<SfxEvent>()
            var accMs = 0L

            project.scenes.forEachIndexed { idx, scene ->
                val sceneStart = accMs
                val sceneDur = scene.durationMs.coerceAtLeast(1_000L)
                accMs += sceneDur

                if (scene.sceneType == SceneType.BLANK_PAUSE ||
                    !scene.sfxEnabled ||
                    scene.sfxStyleOverride == SfxStyle.QUIET
                ) {
                    return@forEachIndexed
                }

                val vol = (project.sfxVolume * scene.sfxVolume).coerceIn(0f, 1.5f)
                if (vol <= 0.01f) return@forEachIndexed

                // Camera swoop on fly-in / orbit / scene transitions
                if (idx > 0 || scene.sceneType == SceneType.FLY_TO_PLACE || scene.sceneType == SceneType.ORBIT_360) {
                    val whooshDur = minOf(780L, (scene.transitionMs * 0.55f).toLong().coerceAtLeast(320L))
                    events.add(
                        SfxEvent(
                            timeMs = sceneStart,
                            durationMs = whooshDur,
                            type = SfxType.WHOOSH_CAMERA,
                            volume = vol * 0.55f,
                            pitchSeed = idx
                        )
                    )
                }

                val resolvedStyle = resolveEffectiveSfxStyle(scene)
                val timingBaseMs = if (scene.actionFullClipTiming) sceneDur else scene.transitionMs.coerceIn(300L, sceneDur)
                val startFrac = scene.actionStartFraction.coerceIn(0f, 0.88f)
                val endFrac = scene.actionEndFraction.coerceIn((startFrac + 0.08f).coerceAtMost(1f), 1.0f)
                val actionStartMs = sceneStart + (timingBaseMs * startFrac).toLong()
                val actionEndMs = sceneStart + (timingBaseMs * endFrac).toLong()
                val actionSpanMs = (actionEndMs - actionStartMs).coerceAtLeast(320L)

                when (resolvedStyle) {
                    SfxStyle.MISSILE_STRIKE -> {
                        val schedules = computeMissileSchedules(scene, sceneStart)
                        val step = if (schedules.size > 10) (schedules.size / 10).coerceAtLeast(1) else 1
                        schedules.forEachIndexed { mIdx, ms ->
                            if (mIdx % step != 0 && mIdx != schedules.lastIndex) return@forEachIndexed
                            val waveGain = if (schedules.size > 1) 0.78f else 1.0f
                            events.add(
                                SfxEvent(
                                    timeMs = ms.launchTimeMs,
                                    durationMs = minOf(750L, (ms.impactTimeMs - ms.launchTimeMs).coerceAtLeast(320L)),
                                    type = SfxType.MISSILE_LAUNCH,
                                    volume = vol * waveGain,
                                    pitchSeed = mIdx
                                )
                            )
                            events.add(
                                SfxEvent(
                                    timeMs = ms.impactTimeMs,
                                    durationMs = 1_150L,
                                    type = SfxType.EXPLOSION_BLAST,
                                    volume = vol * (if (mIdx == 0) 1.05f else 0.72f),
                                    pitchSeed = mIdx + 7
                                )
                            )
                        }
                    }

                    SfxStyle.BORDER_DRAW -> {
                        val revealWindow = if (scene.borderDrawSpeedSlow) 0.78f else 0.38f
                        val drawDur = ((sceneDur * (endFrac - startFrac) * revealWindow)).toLong().coerceIn(450L, 4_500L)
                        events.add(
                            SfxEvent(
                                timeMs = sceneStart + (sceneDur * startFrac).toLong(),
                                durationMs = drawDur,
                                type = SfxType.BORDER_TRACE,
                                volume = vol * 0.75f,
                                pitchSeed = idx
                            )
                        )
                    }

                    SfxStyle.JET_FLYBY -> {
                        events.add(
                            SfxEvent(
                                timeMs = actionStartMs,
                                durationMs = actionSpanMs.coerceIn(650L, 3_200L),
                                type = SfxType.JET_FLYBY,
                                volume = vol * 0.85f,
                                pitchSeed = idx
                            )
                        )
                    }

                    SfxStyle.TANK_ARMOR -> {
                        events.add(
                            SfxEvent(
                                timeMs = actionStartMs,
                                durationMs = actionSpanMs.coerceIn(700L, 3_600L),
                                type = SfxType.TANK_RUMBLE,
                                volume = vol * 0.78f,
                                pitchSeed = idx
                            )
                        )
                    }

                    SfxStyle.SUBMARINE_SONAR -> {
                        var pingT = sceneStart + 180L
                        var pIdx = 0
                        while (pingT < sceneStart + sceneDur - 300L && pIdx < 8) {
                            events.add(
                                SfxEvent(
                                    timeMs = pingT,
                                    durationMs = 820L,
                                    type = SfxType.SUBMARINE_SONAR,
                                    volume = vol * 0.80f,
                                    pitchSeed = pIdx
                                )
                            )
                            pingT += 1_250L
                            pIdx++
                        }
                    }

                    SfxStyle.SATELLITE_SCAN -> {
                        var scanT = sceneStart + 160L
                        var sIdx = 0
                        while (scanT < sceneStart + sceneDur - 250L && sIdx < 8) {
                            events.add(
                                SfxEvent(
                                    timeMs = scanT,
                                    durationMs = 640L,
                                    type = SfxType.SATELLITE_SCAN,
                                    volume = vol * 0.72f,
                                    pitchSeed = sIdx
                                )
                            )
                            scanT += 1_050L
                            sIdx++
                        }
                    }

                    SfxStyle.ARMY_MARCH -> {
                        val marchEnd = minOf(sceneStart + sceneDur - 150L, actionStartMs + maxOf(actionSpanMs, 2_200L))
                        var stepT = actionStartMs
                        var stepIdx = 0
                        val cadence = (460f / scene.actionSpeed.multiplier).toLong().coerceIn(240L, 700L)
                        while (stepT < marchEnd && stepIdx < 24) {
                            events.add(
                                SfxEvent(
                                    timeMs = stepT,
                                    durationMs = 180L,
                                    type = SfxType.ARMY_MARCH_STEP,
                                    volume = vol * 0.65f,
                                    pitchSeed = stepIdx
                                )
                            )
                            stepT += cadence
                            stepIdx++
                        }
                    }

                    SfxStyle.AUTO, SfxStyle.QUIET -> Unit
                }

                // Explosion standalone crater (non-route missile scene)
                if (scene.impactCraterFire && scene.vehicleType != VehicleType.MISSILE) {
                    events.add(
                        SfxEvent(
                            timeMs = sceneStart + (sceneDur * 0.28f).toLong(),
                            durationMs = 1_100L,
                            type = SfxType.EXPLOSION_BLAST,
                            volume = vol * 0.95f,
                            pitchSeed = idx + 3
                        )
                    )
                }

                // Callout / Alert / Hook badge pop
                if (scene.calloutOverlay != null || scene.hookTitleText != null || scene.blocBadgeTitle != null) {
                    events.add(
                        SfxEvent(
                            timeMs = sceneStart + 120L,
                            durationMs = 240L,
                            type = SfxType.CALLOUT_POP,
                            volume = vol * (if (scene.calloutOverlay?.isAlert == true) 0.85f else 0.60f),
                            pitchSeed = if (scene.calloutOverlay?.isAlert == true) 1 else 0
                        )
                    )
                }

                // Telemetry counter / Era year ticks
                if (scene.statCounter != null || (scene.startYear != null && scene.endYear != null) ||
                    scene.sceneType == SceneType.COUNTRY_COMPARISON
                ) {
                    val tickCount = minOf(6, (sceneDur / 450L).toInt().coerceAtLeast(2))
                    for (tIdx in 0 until tickCount) {
                        events.add(
                            SfxEvent(
                                timeMs = sceneStart + 220L + tIdx * 340L,
                                durationMs = 70L,
                                type = SfxType.COUNTER_TICK,
                                volume = vol * 0.42f,
                                pitchSeed = tIdx
                            )
                        )
                    }
                }
            }

            return events.sortedBy { it.timeMs }
        }

        private fun resolveEffectiveSfxStyle(scene: AnimationScene): SfxStyle {
            if (scene.sfxStyleOverride != SfxStyle.AUTO) return scene.sfxStyleOverride
            if (scene.sceneType == SceneType.ROUTE_JOURNEY) {
                return when (scene.vehicleType) {
                    VehicleType.MISSILE -> SfxStyle.MISSILE_STRIKE
                    VehicleType.AIRPLANE, VehicleType.DRONE -> SfxStyle.JET_FLYBY
                    VehicleType.TANK, VehicleType.CAR, VehicleType.TRAIN -> SfxStyle.TANK_ARMOR
                    VehicleType.SUBMARINE, VehicleType.SHIP -> SfxStyle.SUBMARINE_SONAR
                    VehicleType.SATELLITE -> SfxStyle.SATELLITE_SCAN
                    VehicleType.ARMY, VehicleType.PEOPLE -> SfxStyle.ARMY_MARCH
                    VehicleType.NONE -> SfxStyle.BORDER_DRAW
                }
            }
            if (scene.dualMarchUnits.isNotEmpty()) return SfxStyle.ARMY_MARCH
            if (scene.rangeRing != null || scene.vehicleType == VehicleType.SATELLITE) return SfxStyle.SATELLITE_SCAN
            if (scene.vehicleType == VehicleType.SUBMARINE) return SfxStyle.SUBMARINE_SONAR
            if (scene.vehicleType == VehicleType.TANK) return SfxStyle.TANK_ARMOR
            if (scene.sceneType == SceneType.COUNTRY_HIGHLIGHT ||
                scene.highlightCountry != null ||
                scene.extraHighlightCountries.isNotEmpty()
            ) {
                return SfxStyle.BORDER_DRAW
            }
            return SfxStyle.AUTO
        }

        /**
         * Renders synthesized SFX waveforms into [outBuffer] for sample window [startSample, startSample + outBuffer.size).
         */
        fun renderSfxPcmWindow(
            events: List<SfxEvent>,
            startSample: Long,
            outBuffer: ShortArray,
            sampleRate: Int = SAMPLE_RATE,
            loopDurationSamples: Long? = null,
            ambientMood: AmbientSoundMood = AmbientSoundMood.NONE
        ) {
            if (events.isEmpty() && ambientMood == AmbientSoundMood.NONE) {
                outBuffer.fill(0)
                return
            }
            val len = outBuffer.size

            // Collect active events overlapping this chunk
            for (i in 0 until len) {
                val absSample = startSample + i
                val timelineSample = if (loopDurationSamples != null && loopDurationSamples > 0L) {
                    absSample % loopDurationSamples
                } else {
                    absSample
                }
                val timeMs = (timelineSample * 1000.0) / sampleRate
                var mix = if (ambientMood != AmbientSoundMood.NONE) {
                    synthesizeAmbientSample(ambientMood, timelineSample, sampleRate) * 0.50
                } else 0.0
                for (eIdx in events.indices) {
                    val ev = events[eIdx]
                    val dtMs = timeMs - ev.timeMs
                    if (dtMs < 0.0) break
                    if (dtMs > ev.durationMs) continue
                    mix += synthesizeSample(ev, dtMs / 1000.0, ev.durationMs / 1000.0, timelineSample) * ev.volume
                }
                // Warm tanh soft clipping prevents digital distortion even during 30x missile salvos
                val clipped = tanh(mix * 0.92) * 32000.0
                outBuffer[i] = clipped.toInt().coerceIn(-32767, 32767).toShort()
            }
        }

        /**
         * Renders synthesized ambient soundscape (Arctic wind, mystery drone, tension heartbeat, storm).
         */
        fun synthesizeAmbientSample(mood: AmbientSoundMood, sampleIndex: Long, sampleRate: Int): Double {
            if (mood == AmbientSoundMood.NONE) return 0.0
            val t = sampleIndex.toDouble() / sampleRate.toDouble()
            return when (mood) {
                AmbientSoundMood.NONE -> 0.0
                AmbientSoundMood.ARCTIC_WIND -> {
                    val gust = 0.52 + 0.48 * sin(2.0 * PI * 0.14 * t) * sin(2.0 * PI * 0.055 * t + 0.9)
                    val n1 = deterministicNoise(sampleIndex, 91)
                    val n2 = deterministicNoise(sampleIndex - 1, 91)
                    val smoothNoise = (n1 + n2) * 0.5
                    val whistle = sin(2.0 * PI * (310.0 + 70.0 * sin(2.0 * PI * 0.19 * t)) * t) * 0.06
                    (smoothNoise * 0.22 + whistle) * gust
                }
                AmbientSoundMood.MYSTERY_DRONE -> {
                    val lfo = 0.72 + 0.28 * sin(2.0 * PI * 0.12 * t)
                    val sub = sin(2.0 * PI * 55.0 * t) * 0.24
                    val fifth = sin(2.0 * PI * 82.4 * t + sin(2.0 * PI * 0.09 * t) * 0.4) * 0.14
                    val darkPad = sin(2.0 * PI * 110.0 * t) * 0.06 * (0.5 + 0.5 * sin(2.0 * PI * 0.07 * t))
                    (sub + fifth + darkPad) * lfo
                }
                AmbientSoundMood.TENSION_HEARTBEAT -> {
                    val beatPeriod = 0.88
                    val phase = t % beatPeriod
                    val lub = if (phase < 0.16) sin(2.0 * PI * 52.0 * phase) * exp(-phase * 18.0) * 0.48 else 0.0
                    val dub = if (phase in 0.22..0.38) {
                        val dp = phase - 0.22
                        sin(2.0 * PI * 46.0 * dp) * exp(-dp * 22.0) * 0.34
                    } else 0.0
                    val drone = sin(2.0 * PI * 64.0 * t) * 0.08
                    lub + dub + drone
                }
                AmbientSoundMood.STORM_AMBIENCE -> {
                    val rumbleLfo = 0.5 + 0.5 * sin(2.0 * PI * 0.11 * t)
                    val rainHiss = deterministicNoise(sampleIndex, 37) * 0.12
                    val thunder = sin(2.0 * PI * 42.0 * t + rainHiss * 0.6) * 0.18 * rumbleLfo
                    rainHiss + thunder
                }
            }
        }

        /**
         * Mixes background music/voiceover PCM with procedural SFX [events], optional ambient mood,
         * and gentle automatic ducking when speech/music peaks are present.
         */
        fun mixMusicAndSfxChunk(
            musicLoopPcm: ShortArray?,
            musicVolume: Float,
            events: List<SfxEvent>,
            startSample: Long,
            outBuffer: ShortArray,
            sampleRate: Int = SAMPLE_RATE,
            ambientMood: AmbientSoundMood = AmbientSoundMood.NONE,
            autoDuck: Boolean = false
        ) {
            val len = outBuffer.size
            val sfxTemp = if (events.isNotEmpty()) ShortArray(len) else null
            if (sfxTemp != null) {
                renderSfxPcmWindow(events, startSample, sfxTemp, sampleRate, loopDurationSamples = null)
            }
            val mVol = musicVolume.coerceIn(0f, 1.5f).toDouble()
            val mLen = musicLoopPcm?.size ?: 0
            // Measure rough speech/audio energy in this chunk for smooth auto-ducking of ambience & SFX
            var speechEnergy = 0.0
            if (autoDuck && musicLoopPcm != null && mLen > 0) {
                val stride = maxOf(1, len / 64)
                var count = 0
                var idx = 0
                while (idx < len) {
                    speechEnergy += abs(musicLoopPcm[((startSample + idx) % mLen).toInt()] / 32768.0)
                    count++
                    idx += stride
                }
                speechEnergy = if (count > 0) speechEnergy / count else 0.0
            }
            val duckFactor = if (autoDuck && speechEnergy > 0.08) 0.42 else 1.0

            for (i in 0 until len) {
                val musicSample = if (musicLoopPcm != null && mLen > 0 && mVol > 0.001) {
                    (musicLoopPcm[((startSample + i) % mLen).toInt()] / 32768.0) * mVol
                } else 0.0
                val sfxSample = if (sfxTemp != null) (sfxTemp[i] / 32768.0) * (if (autoDuck && speechEnergy > 0.08) 0.68 else 1.0) else 0.0
                val ambientSample = synthesizeAmbientSample(ambientMood, startSample + i, sampleRate) * 0.55 * duckFactor
                val combined = tanh((musicSample + sfxSample + ambientSample) * 0.95) * 32760.0
                outBuffer[i] = combined.toInt().coerceIn(-32767, 32767).toShort()
            }
        }

        private fun synthesizeSample(
            ev: SfxEvent,
            tSec: Double,
            durSec: Double,
            sampleIndex: Long
        ): Double {
            val u = (tSec / durSec.coerceAtLeast(0.01)).coerceIn(0.0, 1.0)
            val noise = deterministicNoise(sampleIndex, ev.pitchSeed)
            return when (ev.type) {
                SfxType.WHOOSH_CAMERA -> {
                    val env = sin(u * PI).coerceAtLeast(0.0)
                    val sweepHz = 110.0 + 260.0 * sin(u * PI)
                    (noise * 0.28 + sin(2.0 * PI * sweepHz * tSec) * 0.14) * env
                }

                SfxType.BORDER_TRACE -> {
                    val env = sin(u * PI) * (0.65 + 0.35 * sin(tSec * 28.0))
                    val humHz = 280.0 + 180.0 * u + (ev.pitchSeed % 3) * 35.0
                    val tick = if (((tSec * 22.0) % 1.0) < 0.25) 0.14 else 0.0
                    (sin(2.0 * PI * humHz * tSec) * 0.22 + noise * tick) * env
                }

                SfxType.MISSILE_LAUNCH -> {
                    val attack = (tSec / 0.04).coerceIn(0.0, 1.0)
                    val decay = exp(-u * 2.3)
                    val pitch = 420.0 * exp(-u * 1.4) + 140.0 + (ev.pitchSeed % 5) * 18.0
                    (noise * 0.42 + sin(2.0 * PI * pitch * tSec) * 0.24) * attack * decay
                }

                SfxType.EXPLOSION_BLAST -> {
                    val attack = (tSec / 0.012).coerceIn(0.0, 1.0)
                    val subEnv = exp(-tSec * 3.8)
                    val crackEnv = exp(-tSec * 9.5)
                    val subFreq = 92.0 * exp(-tSec * 6.5) + 34.0
                    val subBoom = sin(2.0 * PI * subFreq * tSec) * subEnv * 0.72
                    val rumble = noise * crackEnv * 0.52 + sin(2.0 * PI * 48.0 * tSec + noise * 0.8) * subEnv * 0.25
                    (subBoom + rumble) * attack
                }

                SfxType.JET_FLYBY -> {
                    // Doppler shift high -> low as aircraft passes overhead
                    val env = sin(u * PI)
                    val dopplerFreq = 320.0 - 165.0 * u
                    val turbine = sin(2.0 * PI * dopplerFreq * tSec) * 0.18 + sin(2.0 * PI * dopplerFreq * 2.0 * tSec) * 0.08
                    (noise * 0.32 + turbine) * env
                }

                SfxType.TANK_RUMBLE -> {
                    val env = (tSec / 0.08).coerceIn(0.0, 1.0) * (1.0 - (u - 0.85).coerceAtLeast(0.0) / 0.15)
                    val diesel = sin(2.0 * PI * 54.0 * tSec) * 0.30 + sin(2.0 * PI * 81.0 * tSec) * 0.14
                    val clank = if (((tSec * 9.0) % 1.0) < 0.16) noise * 0.25 else 0.0
                    (diesel + clank + noise * 0.10) * env
                }

                SfxType.SUBMARINE_SONAR -> {
                    val pingFreq = 1180.0 + (ev.pitchSeed % 2) * 45.0
                    val env = (tSec / 0.008).coerceIn(0.0, 1.0) * exp(-tSec * 4.4)
                    val echo = if (tSec > 0.24) exp(-(tSec - 0.24) * 5.2) * 0.35 else 0.0
                    sin(2.0 * PI * pingFreq * tSec) * (env + echo) * 0.45
                }

                SfxType.SATELLITE_SCAN -> {
                    val chirp = 760.0 + 680.0 * u
                    val env = sin(u * PI) * exp(-u * 1.8)
                    val dataPulse = if (((tSec * 18.0) % 1.0) < 0.4) 1.0 else 0.45
                    sin(2.0 * PI * chirp * tSec) * env * dataPulse * 0.34
                }

                SfxType.ARMY_MARCH_STEP -> {
                    val env = exp(-tSec * 28.0)
                    val thud = sin(2.0 * PI * (125.0 * exp(-tSec * 24.0) + 52.0) * tSec) * 0.34
                    val crunch = noise * exp(-tSec * 36.0) * 0.24
                    thud * env + crunch
                }

                SfxType.CALLOUT_POP -> {
                    val isAlert = ev.pitchSeed > 0
                    val f1 = if (isAlert) 960.0 else 640.0
                    val f2 = if (isAlert) 1240.0 else 880.0
                    val freq = f1 + (f2 - f1) * u
                    val env = (tSec / 0.008).coerceIn(0.0, 1.0) * exp(-tSec * 15.0)
                    sin(2.0 * PI * freq * tSec) * env * 0.40
                }

                SfxType.COUNTER_TICK -> {
                    val env = exp(-tSec * 55.0)
                    val f = 1450.0 + (ev.pitchSeed % 4) * 85.0
                    sin(2.0 * PI * f * tSec) * env * 0.28
                }
            }
        }

        private fun deterministicNoise(sampleIndex: Long, seed: Int): Double {
            var x = (sampleIndex * 747796405L + seed * 2891336453L) xor 0x9E3779B97F4A7C15uL.toLong()
            x = (x xor (x ushr 30)) * -4658895280553007687L
            x = (x xor (x ushr 27)) * -7723592293110700685L
            x = x xor (x ushr 31)
            return ((x and 0xFFFFL) / 32767.5) - 1.0
        }
    }
}
