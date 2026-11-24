package net.mercadosocial.moneda.features.profile.domain

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy

/**
 * iOS [ImageProcessor] (design D2): `UIImage` already carries the EXIF orientation, so drawing it into a
 * `UIGraphicsImageRenderer` of the target size turns it upright and scales it; then JPEG at quality 1.0, as on
 * Android. Compiled on Linux only: running it needs a Mac.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosImageProcessor : ImageProcessor {

    override suspend fun toUprightJpeg(bytes: ByteArray, maxWidth: Int): ByteArray? = withContext(Dispatchers.IO) {
        if (bytes.isEmpty()) return@withContext null
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        val image = UIImage.imageWithData(data) ?: return@withContext null
        // `size` is in points and already upright; `scale` turns it into pixels.
        val (width, height) = image.size.useContents { (width * image.scale).toInt() to (height * image.scale).toInt() }
        val target = profileImageSize(width, height, rotationDegrees = 0, maxWidth = maxWidth) ?: return@withContext null

        val format = UIGraphicsImageRendererFormat.defaultFormat().apply {
            scale = 1.0
            opaque = true
        }
        val renderer = UIGraphicsImageRenderer(size = CGSizeMake(target.width.toDouble(), target.height.toDouble()), format = format)
        val upright = renderer.imageWithActions { _ ->
            image.drawInRect(CGRectMake(0.0, 0.0, target.width.toDouble(), target.height.toDouble()))
        }
        UIImageJPEGRepresentation(upright, 1.0)?.toByteArray()
    }

    private fun NSData.toByteArray(): ByteArray {
        val size = length.toInt()
        val result = ByteArray(size)
        if (size > 0) result.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
        return result
    }
}
