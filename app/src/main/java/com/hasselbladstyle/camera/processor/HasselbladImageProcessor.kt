package com.hasselbladstyle.camera.processor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.core.ImageProxy
import com.hasselbladstyle.camera.model.HasselbladPreset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

object HasselbladImageProcessor {

    /**
     * Real-time ColorMatrix for Android 12+ RenderEffect viewfinder preview.
     */
    fun buildColorMatrix(preset: HasselbladPreset, intensity: Float): ColorMatrix {
        val t = intensity.coerceIn(0f, 1f)
        val contrast = 1f + (preset.contrast - 1f) * t
        val saturation = 1f + (preset.saturation - 1f) * t
        val warmth = preset.warmth * t
        val lift = preset.shadowLift * t

        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }

        val translate = (-0.5f * contrast + 0.5f) * 255f + lift
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )

        val redScale = 1f + warmth * 0.45f
        val blueScale = 1f - warmth * 0.45f
        val warmthMatrix = ColorMatrix(
            floatArrayOf(
                redScale, 0f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, blueScale, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )

        val result = ColorMatrix()
        result.postConcat(satMatrix)
        result.postConcat(contrastMatrix)
        result.postConcat(warmthMatrix)
        return result
    }

    fun imageProxyToBitmap(image: ImageProxy): Bitmap {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        val rotation = image.imageInfo.rotationDegrees
        if (rotation == 0) return raw

        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }

    /**
     * Builds an HNCS-inspired 256-entry tone curve:
     * - Gently lifts shadows when shadowLift > 0 (HNCS HDR latitude)
     * - Expands midtone tonal separation for medium-format depth
     * - Smoothly compresses highlights above 0.70 to avoid clipping
     */
    private fun buildHncsToneCurveLut(preset: HasselbladPreset, t: Float): IntArray {
        val lut = IntArray(256)
        val midExp = preset.midtoneExpansion * t
        val rolloff = preset.highlightRolloff * t
        val liftNorm = (preset.shadowLift * t) / 255f

        for (i in 0..255) {
            var x = i / 255f

            // Shadow recovery weighted toward darks (preserves pure black anchor)
            if (liftNorm != 0f) {
                val shadowWeight = (1f - x).pow(1.8f)
                x = (x + liftNorm * shadowWeight).coerceIn(0f, 1f)
            }

            // Midtone expansion via gentle Hermite blend
            if (midExp > 0.001f) {
                val sCurve = x * x * (3f - 2f * x)
                x = x * (1f - midExp) + sCurve * midExp
            }

            // Smooth highlight roll-off above 0.70
            if (rolloff > 0.001f && x > 0.70f) {
                val over = (x - 0.70f) / 0.30f
                val compressed = 0.70f + 0.30f * over.pow(1f + rolloff * 1.4f)
                val ceiling = 1f - rolloff * 0.05f
                x = compressed * (1f - rolloff * 0.22f) + (x * ceiling) * (rolloff * 0.22f)
            }

            lut[i] = (x.coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
        }
        return lut
    }

    /**
     * Applies Hasselblad HNCS look + optional XPan 65:24 crop, using row-by-row scanline processing
     * so high-resolution Galaxy S26 Ultra captures process cleanly without OutOfMemoryError.
     */
    fun applyHasselbladLook(
        source: Bitmap,
        preset: HasselbladPreset,
        intensity: Float,
        xpanCrop: Boolean
    ): Bitmap {
        val t = intensity.coerceIn(0f, 1f)

        // Optional XPan 65:24 panoramic center crop
        val working: Bitmap
        if (xpanCrop) {
            val targetAspect = 65f / 24f
            val srcW = source.width
            val srcH = source.height
            val isLandscape = srcW >= srcH
            val cropW: Int
            val cropH: Int
            val startX: Int
            val startY: Int
            if (isLandscape) {
                cropW = srcW
                cropH = (srcW / targetAspect).toInt().coerceIn(1, srcH)
                startX = 0
                startY = (srcH - cropH) / 2
            } else {
                cropH = srcH
                cropW = (srcH / targetAspect).toInt().coerceIn(1, srcW)
                startX = (srcW - cropW) / 2
                startY = 0
            }
            working = Bitmap.createBitmap(source, startX, startY, cropW, cropH)
        } else {
            working = source.copy(Bitmap.Config.ARGB_8888, true)
        }

        if (preset.id == "original" || t <= 0.01f) {
            return working
        }

        val canvas = Canvas(working)

        // 1. Tame Galaxy S26 Ultra digital over-sharpening
        val softAmount = (preset.softBlurRadius * t).coerceIn(0f, 0.70f)
        if (softAmount > 0.03f) {
            val downW = (working.width / 2).coerceAtLeast(1)
            val downH = (working.height / 2).coerceAtLeast(1)
            val softened = Bitmap.createScaledBitmap(working, downW, downH, true)
            val softPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (softAmount * 85f).toInt().coerceIn(0, 110)
            }
            canvas.drawBitmap(
                softened,
                null,
                Rect(0, 0, working.width, working.height),
                softPaint
            )
            softened.recycle()
        }

        // 2. Scanline HNCS color & tone processing
        val width = working.width
        val height = working.height
        val row = IntArray(width)
        val lut = buildHncsToneCurveLut(preset, t)

        val sat = 1f + (preset.saturation - 1f) * t
        val warmth = preset.warmth * t
        val skinProtect = preset.skinProtect * t
        val greenNat = preset.greenNaturalize * t
        val grainAmp = preset.grainStrength * t * 255f
        val isMono = sat <= 0.02f

        var seed = (width * 73856093) xor (height * 19349663) xor 0x6A09E667

        for (y in 0 until height) {
            working.getPixels(row, 0, width, 0, y, width, 1)
            for (x in 0 until width) {
                val px = row[x]
                val a = px ushr 24
                var r = (px ushr 16) and 0xFF
                var g = (px ushr 8) and 0xFF
                var b = px and 0xFF

                if (isMono) {
                    // Balanced medium-format monochrome luminance
                    val luma = (0.31f * r + 0.57f * g + 0.12f * b).toInt().coerceIn(0, 255)
                    val curved = lut[luma]
                    r = curved
                    g = curved
                    b = curved
                } else {
                    var rf = lut[r].toFloat()
                    var gf = lut[g].toFloat()
                    var bf = lut[b].toFloat()

                    // Botanical green naturalization (reduce Samsung's neon green spike)
                    if (greenNat > 0.001f && gf > rf && gf > bf) {
                        val excess = gf - maxOf(rf, bf)
                        gf -= excess * greenNat
                        rf += excess * greenNat * 0.14f
                    }

                    // Skin-tone & warm-hue protection (prevents orange/red clipping on portraits)
                    val isWarmSkin = rf > gf && gf > bf && (rf - bf) > 15f
                    val effectiveSat = if (isWarmSkin && skinProtect > 0.01f) {
                        val skinBlend = ((rf - gf) / 90f).coerceIn(0f, 1f)
                        sat - (sat - 0.94f) * skinProtect * skinBlend
                    } else {
                        sat
                    }

                    val luma = 0.299f * rf + 0.587f * gf + 0.114f * bf
                    rf = luma + (rf - luma) * effectiveSat
                    gf = luma + (gf - luma) * effectiveSat
                    bf = luma + (bf - luma) * effectiveSat

                    // Clean neutral-warm highlight balance
                    if (warmth != 0f) {
                        val hiWeight = (luma / 255f).coerceIn(0.25f, 1f)
                        rf *= 1f + warmth * 0.35f * hiWeight
                        bf *= 1f - warmth * 0.35f * hiWeight
                    }

                    r = rf.toInt().coerceIn(0, 255)
                    g = gf.toInt().coerceIn(0, 255)
                    b = bf.toInt().coerceIn(0, 255)
                }

                // Ultra-fine medium-format sensor grain
                if (grainAmp > 0.15f) {
                    seed = seed xor (seed shl 13)
                    seed = seed xor (seed ushr 17)
                    seed = seed xor (seed shl 5)
                    val noiseNorm = ((seed and 0xFF) / 127.5f) - 1f
                    val lumaNorm = (r + g + b) / 765f
                    val midWeight = 1f - abs(lumaNorm - 0.5f) * 1.4f
                    val delta = (noiseNorm * grainAmp * midWeight.coerceIn(0.25f, 1f)).toInt()
                    r = (r + delta).coerceIn(0, 255)
                    g = (g + delta).coerceIn(0, 255)
                    b = (b + delta).coerceIn(0, 255)
                }

                row[x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
            working.setPixels(row, 0, width, 0, y, width, 1)
        }

        // 3. Gentle optical vignette
        val vignetteAlpha = (preset.vignetteStrength * t).coerceIn(0f, 0.55f)
        if (vignetteAlpha > 0.01f) {
            val cx = width / 2f
            val cy = height / 2f
            val radius = maxOf(width, height) * 0.76f
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx,
                    cy,
                    radius,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        Color.argb((vignetteAlpha * 255).toInt(), 0, 0, 0)
                    ),
                    floatArrayOf(0f, 0.60f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)
        }

        return working
    }

    fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        presetId: String
    ): Uri? {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "HASSEL_${presetId.uppercase(Locale.US)}_$timestamp.jpg"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/HasselbladCam")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null

        resolver.openOutputStream(uri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 96, stream)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }

        return uri
    }
}
