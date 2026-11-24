package net.mercadosocial.moneda.features.profile.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.fixtures.BYTES_0_TO_99_LEGACY_BASE64
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Spec `profile`, "Image processing", on a device (design D2): JPEGs generated here, 2000 × 1500 px stored with a red
 * block in their stored top-left corner and blue elsewhere, tagged with each EXIF orientation.
 */
@RunWith(AndroidJUnit4::class)
class ImageProcessorAndroidTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val processor = AndroidImageProcessor()

    private enum class Corner { TopLeft, TopRight, BottomLeft, BottomRight }

    private fun jpeg(width: Int, height: Int, orientation: Int?): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawColor(Color.BLUE)
            drawRect(0f, 0f, width / 4f, height / 4f, Paint().apply { color = Color.RED })
        }
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }.toByteArray()
        bitmap.recycle()
        if (orientation == null) return bytes
        val file = File(context.cacheDir, "exif-$orientation.jpg").apply { writeBytes(bytes) }
        ExifInterface(file.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        return file.readBytes().also { file.delete() }
    }

    private suspend fun check(orientation: Int, width: Int, height: Int, red: Corner) {
        val out = assertNotNull(processor.toUprightJpeg(jpeg(2000, 1500, orientation)), "orientation $orientation")
        val bitmap = BitmapFactory.decodeByteArray(out, 0, out.size)
        assertEquals(width to height, bitmap.width to bitmap.height, "orientation $orientation")
        // The output carries no orientation: what is decoded is what is shown.
        val exif = ExifInterface(out.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        assertTrue(exif == ExifInterface.ORIENTATION_NORMAL || exif == ExifInterface.ORIENTATION_UNDEFINED, "orientation $orientation")
        val inset = 20
        val points = mapOf(
            Corner.TopLeft to (inset to inset),
            Corner.TopRight to (bitmap.width - 1 - inset to inset),
            Corner.BottomLeft to (inset to bitmap.height - 1 - inset),
            Corner.BottomRight to (bitmap.width - 1 - inset to bitmap.height - 1 - inset),
        )
        points.forEach { (corner, point) ->
            val pixel = bitmap.getPixel(point.first, point.second)
            val isRed = Color.red(pixel) > 200 && Color.blue(pixel) < 60
            val isBlue = Color.blue(pixel) > 200 && Color.red(pixel) < 60
            if (corner == red) assertTrue(isRed, "orientation $orientation: $corner should be red, was #${Integer.toHexString(pixel)}")
            else assertTrue(isBlue, "orientation $orientation: $corner should be blue, was #${Integer.toHexString(pixel)}")
        }
        bitmap.recycle()
    }

    @Test
    fun uprightOrientations() = runTest {
        check(ExifInterface.ORIENTATION_NORMAL, 800, 600, Corner.TopLeft)
        check(ExifInterface.ORIENTATION_ROTATE_180, 800, 600, Corner.BottomRight)
        check(ExifInterface.ORIENTATION_FLIP_HORIZONTAL, 800, 600, Corner.TopRight)
        check(ExifInterface.ORIENTATION_FLIP_VERTICAL, 800, 600, Corner.BottomLeft)
    }

    @Test
    fun turnedOrientations() = runTest {
        check(ExifInterface.ORIENTATION_ROTATE_90, 800, 1067, Corner.TopRight)
        check(ExifInterface.ORIENTATION_ROTATE_270, 800, 1067, Corner.BottomLeft)
        check(ExifInterface.ORIENTATION_TRANSPOSE, 800, 1067, Corner.TopLeft)
        check(ExifInterface.ORIENTATION_TRANSVERSE, 800, 1067, Corner.BottomRight)
    }

    @Test
    fun withoutExifTheImageIsUpright() = runTest {
        val out = assertNotNull(processor.toUprightJpeg(jpeg(2000, 1500, orientation = null)))
        val bitmap = BitmapFactory.decodeByteArray(out, 0, out.size)
        assertEquals(800 to 600, bitmap.width to bitmap.height)
    }

    @Test
    fun aSmallImageIsNotEnlarged() = runTest {
        val out = assertNotNull(processor.toUprightJpeg(jpeg(300, 200, ExifInterface.ORIENTATION_NORMAL)))
        val bitmap = BitmapFactory.decodeByteArray(out, 0, out.size)
        assertEquals(300 to 200, bitmap.width to bitmap.height)
    }

    @Test
    fun aLargePhotoIsDecodedSubsampled() = runTest {
        // 4000 × 3000 (a 12 MP photo): decoded at half size, never fully, then scaled.
        val out = assertNotNull(processor.toUprightJpeg(jpeg(4000, 3000, ExifInterface.ORIENTATION_ROTATE_90)))
        val bitmap = BitmapFactory.decodeByteArray(out, 0, out.size)
        assertEquals(800 to 1067, bitmap.width to bitmap.height)
    }

    @Test
    fun bytesThatAreNotAnImageGiveNull() = runTest {
        assertNull(processor.toUprightJpeg(Random(42).nextBytes(5000)))
        assertNull(processor.toUprightJpeg(ByteArray(0)))
    }

    @Test
    fun legacyBase64IsAndroidBase64Default() {
        assertEquals(Base64.encodeToString(ByteArray(100) { it.toByte() }, Base64.DEFAULT), BYTES_0_TO_99_LEGACY_BASE64)
        for (size in listOf(0, 1, 2, 3, 56, 57, 58, 114, 1000, 4321)) {
            val bytes = Random(size).nextBytes(size)
            assertEquals(Base64.encodeToString(bytes, Base64.DEFAULT), legacyBase64(bytes), "size $size")
        }
    }
}
