package net.mercadosocial.moneda.features.profile.domain

import kotlin.math.roundToInt

/** The width the profile image is scaled to (user decision of 2026-11-24; the legacy app used 400 px). */
const val PROFILE_IMAGE_WIDTH = 800

/**
 * Turns a chosen image into the JPEG that is uploaded as the profile image (spec `profile`, "Image processing";
 * design D2). Implemented per platform (`AndroidImageProcessor`, `IosImageProcessor`), off the main thread.
 */
interface ImageProcessor {
    /**
     * [bytes] turned upright by their EXIF orientation, scaled to [maxWidth] wide keeping the ratio (a narrower image
     * keeps its size, see [profileImageSize]) and encoded as a JPEG; null when [bytes] are not an image.
     */
    suspend fun toUprightJpeg(bytes: ByteArray, maxWidth: Int = PROFILE_IMAGE_WIDTH): ByteArray?
}

data class ImageSize(val width: Int, val height: Int)

/**
 * The size of the uploaded image for a stored image of [width] × [height] px with an EXIF rotation of
 * [rotationDegrees]: the sides swap for 90° and 270°, then the upright image is scaled to [maxWidth] wide keeping the
 * ratio (rounded); a narrower image keeps its size. Null for a size that is not positive.
 */
fun profileImageSize(width: Int, height: Int, rotationDegrees: Int, maxWidth: Int = PROFILE_IMAGE_WIDTH): ImageSize? {
    if (width <= 0 || height <= 0 || maxWidth <= 0) return null
    val quarterTurns = ((rotationDegrees % 360) + 360) % 360 / 90
    val (uprightWidth, uprightHeight) = if (quarterTurns % 2 == 1) height to width else width to height
    if (uprightWidth <= maxWidth) return ImageSize(uprightWidth, uprightHeight)
    val scaledHeight = (uprightHeight.toDouble() * maxWidth / uprightWidth).roundToInt().coerceAtLeast(1)
    return ImageSize(maxWidth, scaledHeight)
}
