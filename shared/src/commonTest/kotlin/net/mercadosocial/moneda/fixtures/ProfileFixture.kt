package net.mercadosocial.moneda.fixtures

/*
 * SYNTHETIC: no real `profile_image/` answer exists (no valid test credentials since 2026-11-23). Built from the
 * legacy `ProfileImageReqRes`, which the legacy app read only for `profile_image` (the stored image's path, which the
 * login and the profile reads also send as a path, e.g. `profiles/persona.jpg`).
 */

/** PUT profile_image/ (HTTP 200), synthetic. */
const val PROFILE_IMAGE_JSON = """{"profile_image": "profiles/persona-nueva.jpg"}"""

/** PUT profile_image/ answered without the path, synthetic. */
const val PROFILE_IMAGE_WITHOUT_PATH_JSON = """{"detail": "ok"}"""

/** Bytes 0..99 as Android's `Base64.encodeToString(bytes, Base64.DEFAULT)` writes them (checked on the device). */
const val BYTES_0_TO_99_LEGACY_BASE64 =
    "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8gISIjJCUmJygpKissLS4vMDEyMzQ1Njc4\n" +
        "OTo7PD0+P0BBQkNERUZHSElKS0xNTk9QUVJTVFVWV1hZWltcXV5fYGFiYw==\n"
