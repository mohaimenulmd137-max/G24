package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.ExportResolution
import com.example.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

/**
 * Real MP4 Video Exporter (H.264 AVC + AAC Audio via MediaCodec & MediaMuxer).
 * Supports 1-second to 60-minute (1 hour) timelines with preloaded real map tiles
 * and streaming mixed background music + procedural map SFX audio muxing.
 */
class Mp4VideoExporter(
    private val context: Context,
    private val tileEngine: RealMapTileEngine
) {

    data class ExportOutput(
        val cacheFilePath: String,
        val shareUri: Uri,
        val galleryUriString: String?,
        val fileSizeMb: Float,
        val durationMs: Long
    )

    private data class EncodedAudioPacket(
        val data: ByteArray,
        val flags: Int,
        val presentationTimeUs: Long
    )

    suspend fun exportProjectToMp4(
        project: VideoProject,
        fps: Int = 24,
        resolution: ExportResolution = ExportResolution.HD_720P,
        onProgress: (Float, String) -> Unit
    ): ExportOutput = withContext(Dispatchers.Default) {
        val safeFps = fps.coerceIn(10, 30)
        val durationMs = project.totalDurationMs.coerceIn(1_000L, 3_600_000L)
        val totalFrames = ((durationMs / 1000.0) * safeFps).toInt().coerceAtLeast(safeFps)
        val frameDurationUs = 1_000_000L / safeFps

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "GeoMotion" }
        val outFile = File(exportDir, "${safeTitle}_${System.currentTimeMillis()}.mp4")
        if (outFile.exists()) outFile.delete()

        // 1. Negotiate hardware/platform video encoder first so we know exact export dimensions
        val candidateResolutions = buildList {
            add(resolution)
            if (resolution == ExportResolution.UHD_4K) {
                add(ExportResolution.FHD_1080P)
                add(ExportResolution.HD_720P)
            }
        }
        val candidateMimes = if (resolution == ExportResolution.UHD_4K) {
            listOf(MediaFormat.MIMETYPE_VIDEO_AVC, MediaFormat.MIMETYPE_VIDEO_HEVC)
        } else {
            listOf(MediaFormat.MIMETYPE_VIDEO_AVC)
        }

        var negotiatedWidth = ((project.aspectRatio.widthPx * resolution.scaleFactor).toInt() / 16) * 16
        var negotiatedHeight = ((project.aspectRatio.heightPx * resolution.scaleFactor).toInt() / 16) * 16
        var negotiatedCodec: MediaCodec? = null
        var codecLabel = "H.264"

        val codecInfos = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        }.getOrDefault(emptyArray())

        outer@ for (candRes in candidateResolutions) {
            val candW = (((project.aspectRatio.widthPx * candRes.scaleFactor).toInt() / 16) * 16).coerceAtLeast(16)
            val candH = (((project.aspectRatio.heightPx * candRes.scaleFactor).toInt() / 16) * 16).coerceAtLeast(16)
            for (mime in candidateMimes) {
                val bitRate = when (candRes) {
                    ExportResolution.FAST_540P -> 2_200_000
                    ExportResolution.HD_720P -> 3_800_000
                    ExportResolution.FHD_1080P -> 6_500_000
                    ExportResolution.UHD_4K -> if (mime == MediaFormat.MIMETYPE_VIDEO_HEVC) 16_000_000 else 22_000_000
                }
                val format = MediaFormat.createVideoFormat(mime, candW, candH).apply {
                    setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                    setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                    setInteger(MediaFormat.KEY_FRAME_RATE, safeFps)
                    setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
                }
                val matchingEncoders = codecInfos.filter { info ->
                    info.isEncoder &&
                        info.supportedTypes.any { it.equals(mime, ignoreCase = true) } &&
                        runCatching {
                            info.getCapabilitiesForType(mime).videoCapabilities?.isSizeSupported(candW, candH) == true
                        }.getOrDefault(false)
                }
                for (encoderInfo in matchingEncoders) {
                    val trialCodec = runCatching {
                        MediaCodec.createByCodecName(encoderInfo.name).apply {
                            configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                        }
                    }.getOrNull()
                    if (trialCodec != null) {
                        negotiatedCodec = trialCodec
                        negotiatedWidth = candW
                        negotiatedHeight = candH
                        codecLabel = if (mime == MediaFormat.MIMETYPE_VIDEO_HEVC) "HEVC" else "H.264"
                        break@outer
                    }
                }
            }
        }

        val width = negotiatedWidth
        val height = negotiatedHeight
        val videoCodec = negotiatedCodec ?: run {
            val fallbackFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, when (resolution) {
                    ExportResolution.FAST_540P -> 2_200_000
                    ExportResolution.HD_720P -> 3_800_000
                    ExportResolution.FHD_1080P -> 6_500_000
                    ExportResolution.UHD_4K -> 22_000_000
                })
                setInteger(MediaFormat.KEY_FRAME_RATE, safeFps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            }
            MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(fallbackFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }
        }

        // 2. Preload ALL real map tiles for exact export resolution, aspect ratio & 3D tilt horizon
        onProgress(0.02f, "Caching full satellite & map tiles...")
        tileEngine.preloadProjectTiles(
            project = project,
            onProgress = onProgress,
            tileZoomBoost = if (resolution == ExportResolution.UHD_4K) 1 else 0,
            targetWidth = width.toFloat(),
            targetHeight = height.toFloat()
        )
        coroutineContext.ensureActive()

        // 3. Prepare streaming Music + Procedural SFX AAC encoder (supports music+SFX OR SFX-only!)
        val sampleRate = SoundEffectsEngine.SAMPLE_RATE
        val audioTrack = project.audioTrack
        val musicLoopPcm = if (audioTrack != null && File(audioTrack.localFilePath).exists() && project.musicVolume > 0.01f) {
            onProgress(0.14f, "Decoding background audio for mix...")
            runCatching { decodeAudioToMono44kPcm(audioTrack.localFilePath, minOf(durationMs, 900_000L)) }.getOrNull()
        } else null
        val sfxEvents = SoundEffectsEngine.buildTimelineSfxEvents(project)
        val hasAudio = musicLoopPcm != null || sfxEvents.isNotEmpty() || project.ambientSoundMood != com.example.model.AmbientSoundMood.NONE

        var aacEncoder: MediaCodec? = null
        var aacOutputFormat: MediaFormat? = null
        val bufferedInitAudio = mutableListOf<EncodedAudioPacket>()
        val totalTimelineSamples = ((durationMs / 1000.0) * sampleRate).toLong().coerceAtLeast(sampleRate.toLong())
        var audioSampleCursor = 0L
        var audioInputDone = false
        var audioOutputDone = false

        if (hasAudio) {
            runCatching {
                val aacFmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
                }
                val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                enc.configure(aacFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                enc.start()
                aacEncoder = enc

                val aacInfo = MediaCodec.BufferInfo()
                var primeLoops = 0
                while (aacOutputFormat == null && !audioOutputDone && primeLoops < 48) {
                    primeLoops++
                    if (!audioInputDone) {
                        val inIdx = enc.dequeueInputBuffer(5_000L)
                        if (inIdx >= 0) {
                            val buf = enc.getInputBuffer(inIdx)!!
                            buf.clear()
                            if (audioSampleCursor >= totalTimelineSamples) {
                                enc.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                audioInputDone = true
                            } else {
                                val chunkCount = minOf(buf.capacity() / 2, (totalTimelineSamples - audioSampleCursor).toInt())
                                val pcmChunk = ShortArray(chunkCount)
                                SoundEffectsEngine.mixMusicAndSfxChunk(
                                    musicLoopPcm = musicLoopPcm,
                                    musicVolume = project.musicVolume,
                                    events = sfxEvents,
                                    startSample = audioSampleCursor,
                                    outBuffer = pcmChunk,
                                    sampleRate = sampleRate,
                                    ambientMood = project.ambientSoundMood,
                                    autoDuck = project.autoDuckMusic
                                )
                                val ordered = buf.order(ByteOrder.LITTLE_ENDIAN)
                                for (i in 0 until chunkCount) ordered.putShort(pcmChunk[i])
                                val ptsUs = (audioSampleCursor * 1_000_000L) / sampleRate
                                audioSampleCursor += chunkCount
                                enc.queueInputBuffer(inIdx, 0, chunkCount * 2, ptsUs, 0)
                            }
                        }
                    }
                    val outIdx = enc.dequeueOutputBuffer(aacInfo, 5_000L)
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        aacOutputFormat = enc.outputFormat
                    } else if (outIdx >= 0) {
                        val outBuf = enc.getOutputBuffer(outIdx)
                        if (outBuf != null && (aacInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && aacInfo.size > 0) {
                            outBuf.position(aacInfo.offset)
                            outBuf.limit(aacInfo.offset + aacInfo.size)
                            val bytes = ByteArray(aacInfo.size)
                            outBuf.get(bytes)
                            bufferedInitAudio.add(EncodedAudioPacket(bytes, aacInfo.flags, aacInfo.presentationTimeUs))
                        }
                        enc.releaseOutputBuffer(outIdx, false)
                        if ((aacInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            audioOutputDone = true
                        }
                    }
                }
            }.onFailure {
                runCatching { aacEncoder?.stop() }
                runCatching { aacEncoder?.release() }
                aacEncoder = null
                aacOutputFormat = null
                bufferedInitAudio.clear()
            }
        }

        onProgress(0.18f, "Initializing $codecLabel encoder (${width}x${height} @ ${safeFps}fps)...")
        val inputSurface = videoCodec.createInputSurface()
        videoCodec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var videoTrackIdx = -1
        var audioTrackIdx = -1
        var muxerStarted = false
        var writtenVideoFrames = 0L

        val renderer = MapCanvasRenderer(tileEngine, context)
        val bufferInfo = MediaCodec.BufferInfo()

        fun drainVideoEncoder(endOfStream: Boolean) {
            if (endOfStream) videoCodec.signalEndOfInputStream()
            while (true) {
                val outIdx = videoCodec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        videoTrackIdx = muxer.addTrack(videoCodec.outputFormat)
                        val aFmt = aacOutputFormat
                        if (aFmt != null) {
                            audioTrackIdx = muxer.addTrack(aFmt)
                        }
                        muxer.start()
                        muxerStarted = true
                    }
                } else if (outIdx >= 0) {
                    val encodedData = videoCodec.getOutputBuffer(outIdx)
                    if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        val fixedInfo = MediaCodec.BufferInfo().apply {
                            set(0, bufferInfo.size, writtenVideoFrames * frameDurationUs, bufferInfo.flags)
                        }
                        muxer.writeSampleData(videoTrackIdx, encodedData, fixedInfo)
                        writtenVideoFrames++
                    }
                    videoCodec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        try {
            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val frameTimeMs = ((frameIdx.toLong() * durationMs) / totalFrames)
                val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    inputSurface.lockHardwareCanvas()
                } else {
                    inputSurface.lockCanvas(null)
                }
                try {
                    renderer.renderFrame(
                        canvas = canvas,
                        width = width.toFloat(),
                        height = height.toFloat(),
                        project = project,
                        timeMs = frameTimeMs,
                        isExportMode = true
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainVideoEncoder(endOfStream = false)

                if (frameIdx % 6 == 0 || frameIdx == totalFrames - 1) {
                    val p = 0.20f + 0.68f * (frameIdx.toFloat() / totalFrames)
                    onProgress(p, "Rendering frame ${frameIdx + 1}/$totalFrames")
                }
            }

            onProgress(0.90f, "Finalizing video stream...")
            drainVideoEncoder(endOfStream = true)

            val enc = aacEncoder
            if (muxerStarted && audioTrackIdx >= 0 && enc != null) {
                onProgress(0.93f, "Mixing music & sound VFX track...")
                for (pkt in bufferedInitAudio) {
                    val info = MediaCodec.BufferInfo().apply {
                        set(0, pkt.data.size, pkt.presentationTimeUs, pkt.flags)
                    }
                    muxer.writeSampleData(audioTrackIdx, ByteBuffer.wrap(pkt.data), info)
                }
                bufferedInitAudio.clear()

                val aacInfo = MediaCodec.BufferInfo()
                while (!audioOutputDone) {
                    coroutineContext.ensureActive()
                    if (!audioInputDone) {
                        val inIdx = enc.dequeueInputBuffer(5_000L)
                        if (inIdx >= 0) {
                            val buf = enc.getInputBuffer(inIdx)!!
                            buf.clear()
                            if (audioSampleCursor >= totalTimelineSamples) {
                                enc.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                audioInputDone = true
                            } else {
                                val chunkCount = minOf(buf.capacity() / 2, (totalTimelineSamples - audioSampleCursor).toInt())
                                val pcmChunk = ShortArray(chunkCount)
                                SoundEffectsEngine.mixMusicAndSfxChunk(
                                    musicLoopPcm = musicLoopPcm,
                                    musicVolume = project.musicVolume,
                                    events = sfxEvents,
                                    startSample = audioSampleCursor,
                                    outBuffer = pcmChunk,
                                    sampleRate = sampleRate,
                                    ambientMood = project.ambientSoundMood,
                                    autoDuck = project.autoDuckMusic
                                )
                                val ordered = buf.order(ByteOrder.LITTLE_ENDIAN)
                                for (i in 0 until chunkCount) ordered.putShort(pcmChunk[i])
                                val ptsUs = (audioSampleCursor * 1_000_000L) / sampleRate
                                audioSampleCursor += chunkCount
                                enc.queueInputBuffer(inIdx, 0, chunkCount * 2, ptsUs, 0)
                            }
                        }
                    }

                    val outIdx = enc.dequeueOutputBuffer(aacInfo, 5_000L)
                    if (outIdx >= 0) {
                        val outBuf = enc.getOutputBuffer(outIdx)
                        if (outBuf != null && (aacInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && aacInfo.size > 0) {
                            outBuf.position(aacInfo.offset)
                            outBuf.limit(aacInfo.offset + aacInfo.size)
                            val fixedInfo = MediaCodec.BufferInfo().apply {
                                set(aacInfo.offset, aacInfo.size, aacInfo.presentationTimeUs, aacInfo.flags)
                            }
                            muxer.writeSampleData(audioTrackIdx, outBuf, fixedInfo)
                        }
                        enc.releaseOutputBuffer(outIdx, false)
                        if ((aacInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            audioOutputDone = true
                        }
                    } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && audioInputDone) {
                        // Continue waiting for EOS packet cleanly
                    }
                }
            }
        } catch (e: Exception) {
            if (outFile.exists()) outFile.delete()
            throw e
        } finally {
            runCatching { aacEncoder?.stop() }
            runCatching { aacEncoder?.release() }
            runCatching { videoCodec.stop() }
            runCatching { videoCodec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }

        onProgress(0.97f, "Saving to device Movies/GeoMotion...")
        val galleryUri = saveToMediaStore(outFile, "${safeTitle}_${System.currentTimeMillis()}.mp4")
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val sizeMb = (outFile.length().toFloat() / (1024f * 1024f)).coerceAtLeast(0.01f)
        onProgress(1.0f, "Export Complete!")

        ExportOutput(
            cacheFilePath = outFile.absolutePath,
            shareUri = shareUri,
            galleryUriString = galleryUri?.toString(),
            fileSizeMb = sizeMb,
            durationMs = durationMs
        )
    }

    private fun decodeAudioToMono44kPcm(filePath: String, maxCycleMs: Long): ShortArray? {
        val extractor = MediaExtractor()
        val decoded = mutableListOf<Short>()
        var srcRate = 44100
        try {
            extractor.setDataSource(filePath)
            var audioIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) {
                    audioIdx = i
                    format = f
                    break
                }
            }
            if (audioIdx == -1 || format == null) return null
            extractor.selectTrack(audioIdx)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1

            val decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(format, null, null, 0)
            decoder.start()

            val info = MediaCodec.BufferInfo()
            var inDone = false
            var outDone = false
            val maxSrcSamples = ((maxCycleMs / 1000.0) * srcRate).toInt() + srcRate

            while (!outDone && decoded.size < maxSrcSamples) {
                if (!inDone) {
                    val inIdx = decoder.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val buf = decoder.getInputBuffer(inIdx)!!
                        val sz = extractor.readSampleData(buf, 0)
                        if (sz < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inDone = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = decoder.dequeueOutputBuffer(info, 5_000L)
                if (outIdx >= 0) {
                    val buf = decoder.getOutputBuffer(outIdx)
                    if (buf != null && info.size > 0) {
                        buf.position(info.offset)
                        buf.limit(info.offset + info.size)
                        val order = buf.order(ByteOrder.LITTLE_ENDIAN)
                        val totalShorts = info.size / 2
                        var i = 0
                        while (i + channels <= totalShorts && decoded.size < maxSrcSamples) {
                            decoded.add(order.getShort(info.offset + i * 2))
                            i += channels
                        }
                    }
                    decoder.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inDone) {
                    break
                }
            }
            runCatching { decoder.stop() }
            runCatching { decoder.release() }
        } catch (_: Exception) {
            return null
        } finally {
            runCatching { extractor.release() }
        }

        if (decoded.isEmpty()) return null
        val targetTotal = ((decoded.size.toDouble() / srcRate) * 44100.0).toInt().coerceAtLeast(44100)
        val out = ShortArray(targetTotal)
        val ratio = srcRate.toDouble() / 44100.0
        for (i in 0 until targetTotal) {
            out[i] = decoded[(i * ratio).toInt().coerceIn(0, decoded.lastIndex)]
        }
        return out
    }

    private fun saveToMediaStore(sourceFile: File, displayName: String): Uri? {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/GeoMotion")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Exception) {
            null
        }
    }
}
