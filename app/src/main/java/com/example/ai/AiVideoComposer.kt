package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

private const val VIDEO_TAG = "AiVideoComposer"

object AiVideoComposer {

    private fun mediaDir(context: Context): File =
        File(context.filesDir, "dharm_media").apply { mkdirs() }

    suspend fun saveBitmapAsPng(
        context: Context,
        bitmap: Bitmap,
        prefix: String
    ): File = withContext(Dispatchers.IO) {
        val file = File(mediaDir(context), "${prefix}_${UUID.randomUUID().toString().take(8)}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        file
    }

    /**
     * Composes a real H.264 `.mp4` video reel from AI-generated keyframe PNGs using
     * Android's hardware/software MediaCodec + MediaMuxer with 24fps smooth Ken Burns
     * motion, crossfades, and dynamic burnt-in scene captions.
     */
    suspend fun encodeVideoReelToMp4(
        context: Context,
        framePaths: List<String>,
        captions: List<String>,
        motionTypes: List<String>,
        title: String,
        aspect: AiAspectChoice = AiAspectChoice.LANDSCAPE,
        secondsPerScene: Float = 2.5f
    ): File? = withContext(Dispatchers.IO) {
        if (framePaths.isEmpty()) return@withContext null

        val bitmaps = framePaths.mapNotNull { path ->
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        }
        if (bitmaps.isEmpty()) return@withContext null

        val (width, height) = when (aspect) {
            AiAspectChoice.SQUARE -> 576 to 576
            AiAspectChoice.PORTRAIT -> 432 to 768
            AiAspectChoice.LANDSCAPE -> 768 to 432
        }
        val fps = 24
        val safeDuration = secondsPerScene.coerceIn(1.2f, 6.0f)
        val framesPerScene = (fps * safeDuration).toInt().coerceAtLeast(12)
        val totalFrames = bitmaps.size * framesPerScene
        val outputFile = File(mediaDir(context), "dharm_reel_${UUID.randomUUID().toString().take(8)}.mp4")

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null
        var muxerStarted = false
        var trackIndex = -1
        var writtenFrameIndex = 0L
        val frameDurationUs = 1_000_000L / fps

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_400_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
            }

            encoder = createSurfaceAvcEncoder()
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                val codec = encoder
                val m = muxer
                if (endOfStream) {
                    codec.signalEndOfInputStream()
                }
                while (true) {
                    val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = m.addTrack(codec.outputFormat)
                                m.start()
                                muxerStarted = true
                            }
                        }
                        outIndex >= 0 -> {
                            val encodedData = codec.getOutputBuffer(outIndex)
                            if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                // Enforce deterministic monotonic PTS matching 24fps so the MP4 plays at full duration
                                bufferInfo.presentationTimeUs = writtenFrameIndex * frameDurationUs
                                writtenFrameIndex++
                                m.writeSampleData(trackIndex, encodedData, bufferInfo)
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(195, 8, 14, 24)
            }
            val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (width < 500) 20f else 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setShadowLayer(4f, 0f, 2f, Color.BLACK)
            }
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(0, 245, 160)
                textSize = 14f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            for (frameIdx in 0 until totalFrames) {
                val sceneIdx = (frameIdx / framesPerScene).coerceAtMost(bitmaps.lastIndex)
                val localFrame = frameIdx % framesPerScene
                val progress = localFrame.toFloat() / framesPerScene.coerceAtLeast(1)

                val bmp = bitmaps[sceneIdx]
                val nextBmp = bitmaps.getOrNull(sceneIdx + 1)
                val caption = captions.getOrElse(sceneIdx) { title }
                val motion = motionTypes.getOrElse(sceneIdx) { "ZOOM_IN" }

                val canvas: Canvas = inputSurface.lockCanvas(null)
                try {
                    canvas.drawColor(Color.BLACK)
                    drawKenBurnsFrame(canvas, bmp, width, height, progress, motion, imgPaint, alpha = 255)

                    if (nextBmp != null && progress > 0.82f) {
                        val fadeAlpha = (((progress - 0.82f) / 0.18f) * 255f).toInt().coerceIn(0, 255)
                        drawKenBurnsFrame(canvas, nextBmp, width, height, 0f, motionTypes.getOrElse(sceneIdx + 1) { "PAN_RIGHT" }, imgPaint, alpha = fadeAlpha)
                    }

                    scrimPaint.shader = LinearGradient(
                        0f, height * 0.58f, 0f, height.toFloat(),
                        Color.TRANSPARENT, Color.argb(218, 4, 8, 16),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, height * 0.58f, width.toFloat(), height.toFloat(), scrimPaint)

                    canvas.drawRoundRect(RectF(16f, 16f, 206f, 44f), 14f, 14f, badgePaint)
                    canvas.drawText("DHARM AI • REEL", 28f, 35f, brandPaint)

                    val maxChars = if (width < 500) 34 else 56
                    val clipped = if (caption.length > maxChars) caption.take(maxChars - 3) + "..." else caption
                    canvas.drawText(clipped, 22f, height - 24f, captionPaint)
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                drainEncoder(endOfStream = false)
            }

            drainEncoder(endOfStream = true)
            if (outputFile.exists() && outputFile.length() > 1024L) outputFile else null
        } catch (t: Throwable) {
            Log.w(VIDEO_TAG, "Hardware MP4 encoding unavailable; falling back to keyframe reel player: ${t.message}")
            runCatching { if (outputFile.exists()) outputFile.delete() }
            null
        } finally {
            runCatching { inputSurface?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            bitmaps.forEach { runCatching { it.recycle() } }
        }
    }

    private fun createSurfaceAvcEncoder(): MediaCodec {
        val list = android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS)
        for (info in list.codecInfos) {
            if (!info.isEncoder) continue
            if (info.supportedTypes.none { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }) continue
            val caps = runCatching { info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC) }.getOrNull() ?: continue
            if (MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface in caps.colorFormats) {
                return MediaCodec.createByCodecName(info.name)
            }
        }
        return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    }

    private fun drawKenBurnsFrame(
        canvas: Canvas,
        bmp: Bitmap,
        targetW: Int,
        targetH: Int,
        progress: Float,
        motion: String,
        paint: Paint,
        alpha: Int
    ) {
        paint.alpha = alpha
        val scaleBase = maxOf(
            targetW.toFloat() / bmp.width.coerceAtLeast(1),
            targetH.toFloat() / bmp.height.coerceAtLeast(1)
        )
        val extraZoom = when (motion.uppercase()) {
            "ZOOM_OUT" -> 1.18f - 0.14f * progress
            "PAN_RIGHT", "PAN_LEFT" -> 1.14f
            else -> 1.04f + 0.15f * progress
        }
        val finalScale = scaleBase * extraZoom
        val drawW = bmp.width * finalScale
        val drawH = bmp.height * finalScale

        val extraX = (drawW - targetW).coerceAtLeast(0f)
        val extraY = (drawH - targetH).coerceAtLeast(0f)
        val panX = when (motion.uppercase()) {
            "PAN_RIGHT" -> -extraX * progress
            "PAN_LEFT" -> -extraX * (1f - progress)
            else -> -extraX * 0.5f
        }
        val panY = -extraY * 0.5f

        val src = Rect(0, 0, bmp.width, bmp.height)
        val dst = RectF(panX, panY, panX + drawW, panY + drawH)
        canvas.drawBitmap(bmp, src, dst, paint)
        paint.alpha = 255
    }
}
