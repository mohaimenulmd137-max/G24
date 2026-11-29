package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.AudioTrackInfo
import com.example.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Real MP4 Video Exporter using Android MediaCodec (H.264 AVC + AAC Audio) & MediaMuxer.
 * Renders frames offscreen using MapCanvasRenderer for 100% parity with the live preview.
 */
class Mp4VideoExporter(private val context: Context) {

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

    private data class PreparedAudioStream(
        val format: MediaFormat,
        val packets: List<EncodedAudioPacket>
    )

    suspend fun exportProjectToMp4(
        project: VideoProject,
        onProgress: (Float, String) -> Unit
    ): ExportOutput = withContext(Dispatchers.Default) {
        val width = project.aspectRatio.widthPx
        val height = project.aspectRatio.heightPx
        val fps = 30
        val durationMs = project.totalDurationMs.coerceIn(3_000L, 120_000L)
        val totalFrames = ((durationMs / 1000.0) * fps).toInt().coerceAtLeast(30)
        val frameDurationUs = 1_000_000L / fps

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "GeoMotion" }
        val outFile = File(exportDir, "${safeTitle}_${System.currentTimeMillis()}.mp4")
        if (outFile.exists()) outFile.delete()

        // 1. Pre-encode AAC audio track if attached
        var preparedAudio: PreparedAudioStream? = null
        val audioTrack = project.audioTrack
        if (audioTrack != null && File(audioTrack.localFilePath).exists()) {
            onProgress(0.05f, "Encoding audio track...")
            preparedAudio = runCatching {
                encodeAudioToAac(audioTrack, durationMs)
            }.getOrNull()
        }

        // 2. Configure H.264 MediaCodec Video Encoder with Surface Input
        onProgress(0.12f, "Initializing H.264 video encoder...")
        val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val videoCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        videoCodec.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = videoCodec.createInputSurface()
        videoCodec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var videoTrackIdx = -1
        var audioTrackIdx = -1
        var muxerStarted = false
        var writtenVideoFrames = 0L

        val renderer = MapCanvasRenderer()
        val bufferInfo = MediaCodec.BufferInfo()

        fun drainVideoEncoder(endOfStream: Boolean) {
            if (endOfStream) {
                videoCodec.signalEndOfInputStream()
            }
            while (true) {
                val outIdx = videoCodec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        videoTrackIdx = muxer.addTrack(videoCodec.outputFormat)
                        if (preparedAudio != null) {
                            audioTrackIdx = muxer.addTrack(preparedAudio.format)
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
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }

        try {
            // 3. Render & encode every frame
            for (frameIdx in 0 until totalFrames) {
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
                        timeMs = frameTimeMs
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainVideoEncoder(endOfStream = false)

                if (frameIdx % 5 == 0 || frameIdx == totalFrames - 1) {
                    val p = 0.15f + 0.72f * (frameIdx.toFloat() / totalFrames)
                    onProgress(p, "Rendering frame ${frameIdx + 1}/$totalFrames")
                }
            }

            onProgress(0.88f, "Finalizing video stream...")
            drainVideoEncoder(endOfStream = true)

            // 4. Write pre-encoded AAC audio packets
            if (muxerStarted && audioTrackIdx >= 0 && preparedAudio != null) {
                onProgress(0.92f, "Muxing synced audio track...")
                for (pkt in preparedAudio.packets) {
                    val buf = ByteBuffer.wrap(pkt.data)
                    val info = MediaCodec.BufferInfo().apply {
                        set(0, pkt.data.size, pkt.presentationTimeUs, pkt.flags)
                    }
                    muxer.writeSampleData(audioTrackIdx, buf, info)
                }
            }
        } finally {
            runCatching { videoCodec.stop() }
            runCatching { videoCodec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }

        onProgress(0.96f, "Saving to device Movies/GeoMotion...")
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

    private fun encodeAudioToAac(track: AudioTrackInfo, targetDurationMs: Long): PreparedAudioStream? {
        // Decode source audio to mono/stereo 44100Hz PCM chunks, then encode to AAC
        val pcmSamples = decodeAudioToMono44kPcm(track.localFilePath, targetDurationMs) ?: return null
        if (pcmSamples.isEmpty()) return null

        val sampleRate = 44100
        val channels = 1
        val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        encoder.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        val packets = mutableListOf<EncodedAudioPacket>()
        var outputFormat: MediaFormat? = null
        val info = MediaCodec.BufferInfo()
        val totalSamples = pcmSamples.size
        var sampleCursor = 0
        var inputDone = false
        var outputDone = false

        try {
            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val buf = encoder.getInputBuffer(inIdx)!!
                        buf.clear()
                        if (sampleCursor >= totalSamples) {
                            encoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val maxSamples = minOf(buf.capacity() / 2, totalSamples - sampleCursor)
                            val ptsUs = (sampleCursor.toLong() * 1_000_000L) / sampleRate
                            val ordered = buf.order(ByteOrder.LITTLE_ENDIAN)
                            for (i in 0 until maxSamples) {
                                ordered.putShort(pcmSamples[sampleCursor + i])
                            }
                            sampleCursor += maxSamples
                            encoder.queueInputBuffer(inIdx, 0, maxSamples * 2, ptsUs, 0)
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(info, 5_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    outputFormat = encoder.outputFormat
                } else if (outIdx >= 0) {
                    val outBuf = encoder.getOutputBuffer(outIdx)
                    if (outBuf != null && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val bytes = ByteArray(info.size)
                        outBuf.get(bytes)
                        packets.add(EncodedAudioPacket(bytes, info.flags, info.presentationTimeUs))
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
        }

        val finalFormat = outputFormat ?: return null
        return if (packets.isNotEmpty()) PreparedAudioStream(finalFormat, packets) else null
    }

    private fun decodeAudioToMono44kPcm(filePath: String, targetDurationMs: Long): ShortArray? {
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
            val maxSrcSamples = ((targetDurationMs / 1000.0) * srcRate).toInt() + srcRate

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
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outDone = true
                    }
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
        val targetTotal = ((targetDurationMs / 1000.0) * 44100).toInt().coerceAtLeast(44100)
        val out = ShortArray(targetTotal)
        val ratio = srcRate.toDouble() / 44100.0
        for (i in 0 until targetTotal) {
            val srcPos = ((i * ratio).toInt()) % decoded.size
            out[i] = decoded[srcPos]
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
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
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
