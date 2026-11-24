package net.mercadosocial.moneda.features.profile.domain

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Android [ImageProcessor] (design D2): reads the EXIF orientation (`android.media.ExifInterface`, API 24), decodes a
 * subsampled bitmap no narrower than the target (never the full 12 MP photo), scales it, turns it upright with a
 * [Matrix] (flips and transposes too) and compresses it to JPEG at quality 100, as the legacy app did.
 */
class AndroidImageProcessor : ImageProcessor {

    override suspend fun toUprightJpeg(bytes: ByteArray, maxWidth: Int): ByteArray? = withContext(Dispatchers.Default) {
        try {
            process(bytes, maxWidth)
        } catch (e: OutOfMemoryError) {
            // A very tall image (a panorama turned upright) can still be too big to decode: treated as unreadable.
            Logger.w(e) { "The chosen image is too large to process" }
            null
        }
    }

    private fun process(bytes: ByteArray, maxWidth: Int): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val orientation = readOrientation(bytes)
        val transposed = orientation in TRANSPOSING
        val target = profileImageSize(bounds.outWidth, bounds.outHeight, if (transposed) 90 else 0, maxWidth)
            ?: return null
        // The size to scale the stored (not yet turned) image to.
        val storedWidth = if (transposed) target.height else target.width
        val storedHeight = if (transposed) target.width else target.height

        val decoded = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, storedWidth) },
        ) ?: return null
        val scaled = if (decoded.width == storedWidth && decoded.height == storedHeight) decoded
        else Bitmap.createScaledBitmap(decoded, storedWidth, storedHeight, true).also { if (it !== decoded) decoded.recycle() }
        val upright = orientationMatrix(orientation)?.let { matrix ->
            Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true).also { if (it !== scaled) scaled.recycle() }
        } ?: scaled

        val out = ByteArrayOutputStream()
        val compressed = upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        upright.recycle()
        return if (compressed) out.toByteArray() else null
    }

    private fun readOrientation(bytes: ByteArray): Int = try {
        ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } catch (e: IOException) {
        Logger.w(e) { "No readable EXIF data: the image is taken as upright" }
        ExifInterface.ORIENTATION_NORMAL
    }

    private companion object {
        /** Legacy `ProfilePresenter`: `Bitmap.CompressFormat.JPEG, 100`. */
        const val JPEG_QUALITY = 100

        /** Orientations whose upright image swaps width and height. */
        val TRANSPOSING = setOf(
            ExifInterface.ORIENTATION_TRANSPOSE,
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_TRANSVERSE,
            ExifInterface.ORIENTATION_ROTATE_270,
        )

        /** The largest power of two that keeps the decoded bitmap at least [targetWidth] wide. */
        fun sampleSize(width: Int, targetWidth: Int): Int {
            var sample = 1
            while (width / (sample * 2) >= targetWidth) sample *= 2
            return sample
        }

        /** The transformation that turns an image stored with [orientation] upright; null when it already is. */
        fun orientationMatrix(orientation: Int): Matrix? = when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { setScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { setRotate(180f) }
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { setScale(1f, -1f) }
            ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply { setRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { setRotate(90f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply { setRotate(-90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { setRotate(-90f) }
            else -> null
        }
    }
}
