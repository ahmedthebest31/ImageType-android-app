package com.ahmedsamy.imagetype.util

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.util.Log
import com.ahmedsamy.imagetype.FontManager

class ImageGenerator(private val context: Context) {
    private val TAG = "ImageGenerator"

    companion object {
        /** The largest side a decoded background is allowed to keep, before sampling. */
        internal const val MAX_BOUND = 2048

        /** Outline thickness as a fraction of the font size. The stroke straddles the glyph
         *  edge, so half of it shows outside the letter. */
        internal const val OUTLINE_STROKE_RATIO = 0.08f

        /** The drop shadow, as fractions of the font size, so it stays proportional from a
         *  small caption to a poster headline. */
        internal const val SHADOW_BLUR_RATIO = 0.08f
        internal const val SHADOW_DX_RATIO = 0.02f
        internal const val SHADOW_DY_RATIO = 0.04f

        /** 65% black (0xA6000000). Black rather than the opposite tone: what a shadow has to
         *  do is separate the text from whatever is behind it, and that works on light, dark
         *  and photographic backgrounds alike. */
        internal const val SHADOW_COLOR = -1509949440
    }

    @Volatile private var cachedBgUri: Uri? = null
    @Volatile private var cachedBgBitmap: Bitmap? = null

    fun generate(
        inputText: String,
        fitText: Boolean,
        fontSize: Float,
        textPosition: TextPosition,
        textColor: TextColor,
        textOutline: Boolean,
        textShadow: Boolean,
        dimensions: ImageDimensions,
        bgType: BgType,
        bgColor: TextColor,
        bgImageUri: Uri?,
        // Resolved by the caller, never re-derived here: a font that could not be
        // loaded must be reported, not quietly replaced with the system typeface.
        typeface: Typeface
    ): Bitmap? {
        return try {
            val width = dimensions.width
            val height = dimensions.height

            // A JPEG save throws the alpha away anyway, so a picture that is not transparent
            // is drawn in RGB_565 and costs half the memory. Transparent output still needs
            // all four channels.
            val config = if (bgType == BgType.Transparent) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            val bitmap = Bitmap.createBitmap(width, height, config)
            val canvas = Canvas(bitmap)

            drawBackground(canvas, width, height, bgType, bgColor, bgImageUri)

            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
            val isArabic = FontManager.containsArabic(inputText)
            textPaint.typeface = typeface

            val paddingX = width * 0.08f
            val paddingY = height * 0.08f
            val maxTextWidth = (width - (paddingX * 2)).coerceAtLeast(100f)
            val maxTextHeight = (height - (paddingY * 2)).coerceAtLeast(100f)

            val textAlignment = getLayoutAlignment(textPosition, isArabic)

            var finalFontSize = fontSize
            if (fitText) {
                finalFontSize = binarySearchBestFontSize(inputText, maxTextWidth, maxTextHeight, textPaint, textAlignment)
            }
            textPaint.textSize = finalFontSize

            val textDir = resolveTextDirection(inputText)
            val staticLayout = StaticLayout.Builder.obtain(
                inputText, 0, inputText.length, textPaint, maxTextWidth.toInt()
            )
                .setAlignment(textAlignment)
                .setTextDirection(textDir)
                .setLineSpacing(0f, 1.1f)
                .setIncludePad(false)
                .build()

            val layoutWidth = staticLayout.width
            val layoutHeight = staticLayout.height
            val translationXY = calculateTranslation(
                textPosition, width.toFloat(), height.toFloat(),
                layoutWidth.toFloat(), layoutHeight.toFloat(), paddingX, paddingY
            )
            val tx = translationXY.first
            val ty = translationXY.second

            if (textOutline) {
                // The outline is a second pass over the same layout: a stroke around the
                // glyphs in the tone opposite to the text, so the letters separate from
                // whatever is behind them. It follows the shape of the letters, which is
                // what makes it a different effect from the shadow below.
                textPaint.style = Paint.Style.STROKE
                textPaint.strokeWidth = finalFontSize * OUTLINE_STROKE_RATIO
                textPaint.strokeJoin = Paint.Join.ROUND
                textPaint.color = if (textColor.isLight) Color.BLACK else Color.WHITE

                canvas.save()
                canvas.translate(tx, ty)
                staticLayout.draw(canvas)
                canvas.restore()
            }

            textPaint.style = Paint.Style.FILL
            textPaint.strokeWidth = 0f
            textPaint.color = textColor.hexColor
            if (textShadow) {
                // A real drop shadow: blurred, offset down and to the right, and sized from
                // the font rather than fixed in pixels, so it looks the same on a 28px
                // caption and a 200px headline. The blur stays under twice the offset so the
                // shadow reads as a shadow rather than a fog around the letters.
                textPaint.setShadowLayer(
                    finalFontSize * SHADOW_BLUR_RATIO,
                    finalFontSize * SHADOW_DX_RATIO,
                    finalFontSize * SHADOW_DY_RATIO,
                    SHADOW_COLOR
                )
            } else {
                textPaint.clearShadowLayer()
            }

            canvas.save()
            canvas.translate(tx, ty)
            staticLayout.draw(canvas)
            canvas.restore()

            bitmap
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "Not enough memory to render the image", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Exception during native image generation rendering", e)
            null
        }
    }

    internal fun binarySearchBestFontSize(
        text: String,
        maxWidth: Float,
        maxHeight: Float,
        paint: TextPaint,
        alignment: Layout.Alignment,
        minSize: Float = 10f,
        maxSize: Float = 400f
    ): Float {
        if (text.isBlank()) return minSize
        var low = minSize
        var high = maxSize
        var bestSize = low
        val textDir = resolveTextDirection(text)
        for (i in 0..14) {
            val mid = (low + high) / 2f
            paint.textSize = mid
            val testLayout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.toInt())
                .setAlignment(alignment)
                .setTextDirection(textDir)
                .setLineSpacing(0f, 1.1f)
                .setIncludePad(false)
                .build()
            val fitsHeight = testLayout.height <= maxHeight
            val fitsWordWidth = widestWordWidth(text, paint) <= maxWidth
            if (fitsHeight && fitsWordWidth) {
                bestSize = mid
                low = mid + 1f
            } else {
                high = mid - 1f
            }
        }
        return bestSize
    }

    internal fun widestWordWidth(text: String, paint: TextPaint): Float {
        val tokens = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return 0f
        return tokens.maxOf { paint.measureText(it) }
    }

    internal fun resolveTextDirection(text: String): TextDirectionHeuristic {
        return when (firstStrongIsRtl(text)) {
            true -> TextDirectionHeuristics.FIRSTSTRONG_RTL
            false -> TextDirectionHeuristics.FIRSTSTRONG_LTR
            null -> TextDirectionHeuristics.LOCALE
        }
    }

    internal fun firstStrongIsRtl(text: String): Boolean? {
        for (ch in text) {
            val dir = Character.getDirectionality(ch)
            when (dir) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE -> return true

                Character.DIRECTIONALITY_LEFT_TO_RIGHT,
                Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
                Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE -> return false

                else -> Unit
            }
        }
        return null
    }

    private fun calculateTranslation(
        pos: TextPosition,
        canvasW: Float,
        canvasH: Float,
        layoutW: Float,
        layoutH: Float,
        padX: Float,
        padY: Float
    ): Pair<Float, Float> {
        val x: Float
        val y: Float
        when (pos) {
            TextPosition.TopLeft -> { x = padX; y = padY }
            TextPosition.TopCenter -> { x = (canvasW - layoutW) / 2f; y = padY }
            TextPosition.TopRight -> { x = canvasW - layoutW - padX; y = padY }
            TextPosition.MiddleLeft -> { x = padX; y = (canvasH - layoutH) / 2f }
            TextPosition.Center -> { x = (canvasW - layoutW) / 2f; y = (canvasH - layoutH) / 2f }
            TextPosition.MiddleRight -> { x = canvasW - layoutW - padX; y = (canvasH - layoutH) / 2f }
            TextPosition.BottomLeft -> { x = padX; y = canvasH - layoutH - padY }
            TextPosition.BottomCenter -> { x = (canvasW - layoutW) / 2f; y = canvasH - layoutH - padY }
            TextPosition.BottomRight -> { x = canvasW - layoutW - padX; y = canvasH - layoutH - padY }
        }
        return Pair(x.coerceAtLeast(0f), y.coerceAtLeast(0f))
    }

    private fun getLayoutAlignment(pos: TextPosition, isArabic: Boolean): Layout.Alignment {
        return when {
            pos.value.contains("Left") -> {
                if (isArabic) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
            }
            pos.value.contains("Right") -> {
                if (isArabic) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_OPPOSITE
            }
            else -> Layout.Alignment.ALIGN_CENTER
        }
    }

    private fun drawBackground(canvas: Canvas, w: Int, h: Int, bgType: BgType, bgColor: TextColor, bgImageUri: Uri?) {
        val paint = Paint().apply { style = Paint.Style.FILL }
        when (bgType) {
            BgType.SolidColor -> {
                paint.color = bgColor.hexColor
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            BgType.Transparent -> {
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            }
            BgType.ExistingImage -> {
                val uri = bgImageUri
                if (uri == null) {
                    cachedBgUri = null
                    cachedBgBitmap = null
                }
                if (uri != null) {
                    try {
                        val sourceBitmap = loadUriBitmap(uri)
                        if (sourceBitmap != null) {
                            val scaledBg = scaleCenterCrop(sourceBitmap, w, h)
                            canvas.drawBitmap(scaledBg, 0f, 0f, paint)
                            // The scaled copy is this call's own; the decoded source stays
                            // cached for the next frame.
                            if (scaledBg !== sourceBitmap && !scaledBg.isRecycled) scaledBg.recycle()
                        } else {
                            paint.color = Color.DKGRAY
                            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to load existing background image from Uri: $uri", e)
                        paint.color = Color.DKGRAY
                        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                    }
                } else {
                    paint.color = Color.DKGRAY
                    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                }
            }
        }
    }

    /**
     * How much to shrink a background image while decoding it.
     *
     * Either dimension being over the bound is enough. The check used to require both, so
     * a long screenshot or a panorama - narrow in one axis, enormous in the other - was
     * never sampled and decoded at full size.
     */
    internal fun sampleSizeFor(width: Int, height: Int, maxBound: Int = MAX_BOUND): Int {
        if (width <= 0 || height <= 0) return 1
        if (width <= maxBound && height <= maxBound) return 1
        val halfW = width / 2
        val halfH = height / 2
        var sampleSize = 1
        while ((halfW / sampleSize) >= maxBound || (halfH / sampleSize) >= maxBound) {
            sampleSize *= 2
        }
        return sampleSize
    }

    /**
     * How large a background is allowed to decode on this device. A phone that reports itself
     * as low on memory gets half the bound, which is a quarter of the pixels.
     */
    private val maxBound: Int by lazy {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (activityManager?.isLowRamDevice == true) MAX_BOUND / 2 else MAX_BOUND
    }

    private fun loadUriBitmap(uri: Uri): Bitmap? {
        if (uri == cachedBgUri && cachedBgBitmap != null && !cachedBgBitmap!!.isRecycled) {
            return cachedBgBitmap
        }
        return try {
            val contentResolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            val sampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxBound)

            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
            // The bitmap being replaced is the renderer's own cache, so it can be freed here
            // without touching anything the screen is drawing.
            val previous = cachedBgBitmap
            if (previous != null && previous !== bitmap && !previous.isRecycled) previous.recycle()
            cachedBgUri = uri
            cachedBgBitmap = bitmap
            bitmap
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "Not enough memory to decode the background image $uri", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Stream error loading background", e)
            null
        }
    }

    private fun scaleCenterCrop(source: Bitmap, destW: Int, destH: Int): Bitmap {
        val sW = source.width
        val sH = source.height
        val scaleX = destW.toFloat() / sW
        val scaleY = destH.toFloat() / sH
        val scale = maxOf(scaleX, scaleY)
        val scaledW = scale * sW
        val scaledH = scale * sH
        val left = (destW - scaledW) / 2f
        val top = (destH - scaledH) / 2f
        val targetRect = RectF(left, top, left + scaledW, top + scaledH)
        val destBitmap = Bitmap.createBitmap(destW, destH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(destBitmap)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, targetRect, paint)
        return destBitmap
    }
}
