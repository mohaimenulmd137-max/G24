package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.AudioTrackInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Self-contained Audio Import, PCM Waveform Analyzer, Beat/BPM Detector,
 * Procedural Offline Synth Beat Generator, and Synchronized MediaPlayer Engine.
 */
class AudioSyncEngine(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var preparedPath: String? = null
    private var currentVolume: Float = 0.7f

    data class BuiltInPreset(
        val id: String,
        val title: String,
        val bpm: Int,
        val durationSec: Int
    )

    val builtInPresets = listOf(
        BuiltInPreset("synth_cinematic", "Cinematic Pulse (110 BPM)", 110, 24),
        BuiltInPreset("synth_cyber", "Cyber Beat Drive (128 BPM)", 128, 20),
        BuiltInPreset("synth_lofi", "Ambient Drift (92 BPM)", 92, 24)
    )

    suspend fun loadBuiltInTrack(preset: BuiltInPreset): AudioTrackInfo = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "audio").apply { mkdirs() }
        val wavFile = File(dir, "${preset.id}.wav")
        if (!wavFile.exists() || wavFile.length() < 1024) {
            generateSynthWav(wavFile, preset.bpm, preset.durationSec)
        }
        analyzeWavOrMediaFile(
            id = preset.id,
            displayName = preset.title,
            file = wavFile,
            sourceUri = null,
            isBuiltIn = true,
            fallbackBpm = preset.bpm
        )
    }

    suspend fun importAudioFromUri(uri: Uri): AudioTrackInfo = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "audio").apply { mkdirs() }
        val displayName = queryDisplayName(uri) ?: "Custom_Audio_${System.currentTimeMillis()}.m4a"
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(dir, "${System.currentTimeMillis()}_$safeName")

        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Could not open selected audio file.")

        analyzeWavOrMediaFile(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            file = destFile,
            sourceUri = uri.toString(),
            isBuiltIn = false,
            fallbackBpm = 115
        )
    }

    suspend fun saveVoiceoverPcmToWav(
        pcmSamples: ShortArray,
        sampleRate: Int,
        displayName: String = "Voiceover_Narration"
    ): AudioTrackInfo = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "audio").apply { mkdirs() }
        val outFile = File(dir, "voiceover_${System.currentTimeMillis()}.wav")
        val pcmBytes = ByteArray(pcmSamples.size * 2)
        for (i in pcmSamples.indices) {
            val s = pcmSamples[i].toInt()
            pcmBytes[i * 2] = (s and 0xFF).toByte()
            pcmBytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
        }
        FileOutputStream(outFile).use { fos ->
            writeWavHeader(fos, pcmBytes.size, sampleRate, 1, 16)
            fos.write(pcmBytes)
        }
        analyzeWavOrMediaFile(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            file = outFile,
            sourceUri = null,
            isBuiltIn = false,
            fallbackBpm = 100
        )
    }

    private fun analyzeWavOrMediaFile(
        id: String,
        displayName: String,
        file: File,
        sourceUri: String?,
        isBuiltIn: Boolean,
        fallbackBpm: Int
    ): AudioTrackInfo {
        val analysis = decodeAndAnalyzeBeats(file, fallbackBpm)
        return AudioTrackInfo(
            id = id,
            displayName = displayName,
            localFilePath = file.absolutePath,
            sourceUriString = sourceUri,
            durationMs = analysis.durationMs.coerceAtLeast(3_000L),
            bpm = analysis.bpm,
            waveformBins = analysis.waveformBins,
            beatTimestampsMs = analysis.beatTimestampsMs,
            isBuiltIn = isBuiltIn
        )
    }

    private data class AudioAnalysisResult(
        val durationMs: Long,
        val bpm: Int,
        val waveformBins: List<Float>,
        val beatTimestampsMs: List<Long>
    )

    private fun decodeAndAnalyzeBeats(file: File, fallbackBpm: Int): AudioAnalysisResult {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex == -1 || format == null) {
                return fallbackAnalysis(18_000L, fallbackBpm)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 18_000_000L
            val durationMs = (durationUs / 1000L).coerceIn(2_000L, 600_000L)

            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            // Divide audio into ~150 energy windows for waveform & onset detection
            val numFrames = 160
            val energyBins = DoubleArray(numFrames)
            val sampleCounts = IntArray(numFrames)

            val bufferInfo = MediaCodec.BufferInfo()
            var isInputDone = false
            var isOutputDone = false
            var totalSamplesProcessed = 0L
            val estimatedTotalSamples = max(1L, (durationMs * sampleRate) / 1000L)

            while (!isOutputDone) {
                if (!isInputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        val shortCount = bufferInfo.size / 2
                        val stride = max(1, channels)
                        val order = outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        var idx = 0
                        while (idx + stride <= shortCount) {
                            val sample = order.getShort(bufferInfo.offset + idx * 2).toDouble() / 32768.0
                            val binIdx = ((totalSamplesProcessed * numFrames) / estimatedTotalSamples)
                                .toInt()
                                .coerceIn(0, numFrames - 1)
                            energyBins[binIdx] += sample * sample
                            sampleCounts[binIdx]++
                            totalSamplesProcessed++
                            idx += stride
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        isOutputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && isInputDone) {
                    // Timeout guard
                    break
                }
            }

            codec.stop()
            codec.release()
            extractor.release()

            val rms = DoubleArray(numFrames) { i ->
                if (sampleCounts[i] > 0) sqrt(energyBins[i] / sampleCounts[i]) else 0.0
            }
            val maxRms = rms.maxOrNull()?.coerceAtLeast(0.01) ?: 1.0
            val normalizedBins = rms.map { (it / maxRms).toFloat().coerceIn(0.08f, 1.0f) }

            // Adaptive local threshold onset/beat peak picking
            val beatTimes = mutableListOf<Long>()
            val windowHalf = 4
            var lastBeatMs = -500L
            for (i in 1 until numFrames - 1) {
                val start = max(0, i - windowHalf)
                val end = minOf(numFrames - 1, i + windowHalf)
                val localAvg = (start..end).map { normalizedBins[it] }.average()
                val cur = normalizedBins[i]
                val isLocalPeak = cur >= normalizedBins[i - 1] && cur >= normalizedBins[i + 1]
                if (isLocalPeak && cur > localAvg * 1.16 && cur > 0.25f) {
                    val timeMs = (i.toLong() * durationMs) / numFrames
                    if (timeMs - lastBeatMs >= 320L) {
                        beatTimes.add(timeMs)
                        lastBeatMs = timeMs
                    }
                }
            }

            val finalBeats = if (beatTimes.size >= 4) {
                beatTimes
            } else {
                generateGridBeats(durationMs, fallbackBpm)
            }

            val detectedBpm = estimateBpm(finalBeats, fallbackBpm)
            return AudioAnalysisResult(durationMs, detectedBpm, normalizedBins, finalBeats)
        } catch (_: Exception) {
            try {
                extractor.release()
            } catch (_: Exception) {
            }
            return fallbackAnalysis(18_000L, fallbackBpm)
        }
    }

    private fun estimateBpm(beats: List<Long>, fallback: Int): Int {
        if (beats.size < 3) return fallback
        val intervals = beats.zipWithNext { a, b -> b - a }.filter { it in 280L..1200L }
        if (intervals.isEmpty()) return fallback
        val median = intervals.sorted()[intervals.size / 2]
        return (60_000.0 / median).toInt().coerceIn(70, 175)
    }

    private fun generateGridBeats(durationMs: Long, bpm: Int): List<Long> {
        val interval = (60_000L / bpm.coerceIn(60, 180))
        val beats = mutableListOf<Long>()
        var t = 0L
        while (t < durationMs) {
            beats.add(t)
            t += interval
        }
        return beats
    }

    private fun fallbackAnalysis(durationMs: Long, bpm: Int): AudioAnalysisResult {
        val bins = List(120) { i -> (0.3f + 0.65f * abs(sin(i * 0.45))).toFloat() }
        return AudioAnalysisResult(durationMs, bpm, bins, generateGridBeats(durationMs, bpm))
    }

    /**
     * Generates a clean, musical, percussive + melodic 16-bit PCM WAV track entirely on-device.
     */
    private fun generateSynthWav(outFile: File, bpm: Int, durationSec: Int) {
        val sampleRate = 22050
        val totalSamples = sampleRate * durationSec
        val beatSamples = (sampleRate * 60.0 / bpm).toInt()
        val pcmBytes = ByteArray(totalSamples * 2)
        val bassNotes = doubleArrayOf(65.41, 73.42, 82.41, 98.00) // C2, D2, E2, G2
        val padNotes = doubleArrayOf(261.63, 329.63, 392.00, 493.88) // C4, E4, G4, B4

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val posInBeat = i % beatSamples
            val beatTime = posInBeat.toDouble() / sampleRate
            val beatIndex = i / beatSamples

            // Punchy kick on every beat
            val kickFreq = 140.0 * exp(-beatTime * 22.0) + 46.0
            val kickEnv = exp(-beatTime * 11.0)
            val kick = sin(2.0 * PI * kickFreq * beatTime) * kickEnv * 0.55

            // Crisp hi-hat on off-beats
            val halfBeatPos = (i + beatSamples / 2) % beatSamples
            val hatTime = halfBeatPos.toDouble() / sampleRate
            val hatEnv = exp(-hatTime * 45.0)
            val pseudoNoise = sin(i * 12.9898) * 43758.5453
            val white = (pseudoNoise - kotlin.math.floor(pseudoNoise)) * 2.0 - 1.0
            val hiHat = white * hatEnv * 0.14

            // Warm arpeggiated bass & pad
            val chordIdx = (beatIndex / 4) % bassNotes.size
            val bassFreq = bassNotes[chordIdx]
            val padFreq = padNotes[(beatIndex) % padNotes.size]
            val bass = sin(2.0 * PI * bassFreq * t) * 0.22
            val pad = sin(2.0 * PI * padFreq * t) * exp(-beatTime * 3.5) * 0.16

            val mixed = (kick + hiHat + bass + pad).coerceIn(-0.95, 0.95)
            val s = (mixed * 32767.0).toInt().toShort()
            pcmBytes[i * 2] = (s.toInt() and 0xFF).toByte()
            pcmBytes[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
        }

        FileOutputStream(outFile).use { fos ->
            writeWavHeader(fos, totalSamples * 2, sampleRate, 1, 16)
            fos.write(pcmBytes)
        }
    }

    private fun writeWavHeader(
        out: FileOutputStream,
        audioLen: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val totalDataLen = audioLen + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(totalDataLen)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1.toShort())
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort((channels * bitsPerSample / 8).toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray())
        header.putInt(audioLen)
        out.write(header.array())
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1.0f)
        runCatching {
            mediaPlayer?.setVolume(currentVolume, currentVolume)
        }
    }

    fun prepareAudio(track: AudioTrackInfo?, volume: Float = currentVolume) {
        currentVolume = volume.coerceIn(0f, 1.0f)
        if (track == null) {
            stopAndRelease()
            return
        }
        if (preparedPath == track.localFilePath && mediaPlayer != null) {
            setVolume(currentVolume)
            return
        }
        stopAndRelease()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(track.localFilePath)
                isLooping = true
                setVolume(currentVolume, currentVolume)
                prepare()
            }
            mediaPlayer = mp
            preparedPath = track.localFilePath
        } catch (_: Exception) {
            mediaPlayer = null
            preparedPath = null
        }
    }

    fun playFrom(positionMs: Long) {
        val mp = mediaPlayer ?: return
        try {
            mp.setVolume(currentVolume, currentVolume)
            val dur = mp.duration.takeIf { it > 0 } ?: return
            mp.seekTo((positionMs % dur).toInt())
            if (!mp.isPlaying) mp.start()
        } catch (_: Exception) {
        }
    }

    fun pause() {
        try {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        } catch (_: Exception) {
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        try {
            val dur = mp.duration.takeIf { it > 0 } ?: return
            mp.seekTo((positionMs % dur).toInt())
        } catch (_: Exception) {
        }
    }

    fun stopAndRelease() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        preparedPath = null
    }
}
