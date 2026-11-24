package net.mercadosocial.moneda.features.profile.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Spec `profile`, "Image processing": upright, then 800 px wide; a narrower image keeps its size. */
class ProfileImageSizeTest {

    @Test
    fun landscapePhoto() {
        assertEquals(ImageSize(800, 600), profileImageSize(4000, 3000, rotationDegrees = 0))
        assertEquals(ImageSize(800, 600), profileImageSize(4000, 3000, rotationDegrees = 180))
    }

    @Test
    fun portraitCameraPhoto() {
        assertEquals(ImageSize(800, 1067), profileImageSize(4000, 3000, rotationDegrees = 90))
        assertEquals(ImageSize(800, 1067), profileImageSize(4000, 3000, rotationDegrees = 270))
        assertEquals(ImageSize(800, 1067), profileImageSize(4000, 3000, rotationDegrees = -90))
    }

    @Test
    fun smallImageKeepsItsSize() {
        assertEquals(ImageSize(300, 200), profileImageSize(300, 200, rotationDegrees = 0))
        assertEquals(ImageSize(200, 300), profileImageSize(300, 200, rotationDegrees = 90))
        assertEquals(ImageSize(800, 450), profileImageSize(800, 450, rotationDegrees = 0))
    }

    @Test
    fun oddRatiosAreRounded() {
        assertEquals(ImageSize(800, 533), profileImageSize(1200, 799, rotationDegrees = 0))     // 532.67
        assertEquals(ImageSize(800, 1), profileImageSize(5000, 2, rotationDegrees = 0))       // 0.32, at least 1 px
    }

    @Test
    fun aDifferentMaximumWidth() {
        assertEquals(ImageSize(400, 300), profileImageSize(4000, 3000, rotationDegrees = 0, maxWidth = 400))
    }

    @Test
    fun sizesThatAreNotPositiveAreRejected() {
        assertNull(profileImageSize(0, 3000, rotationDegrees = 0))
        assertNull(profileImageSize(4000, -1, rotationDegrees = 0))
    }
}
