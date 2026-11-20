package net.mercadosocial.moneda.util

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** Runs on a device: the Android Keystore does not exist on the JVM. */
@RunWith(AndroidJUnit4::class)
class AndroidSecureStorageTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs = context.getSharedPreferences(AndroidSecureStorage.FILE_NAME, Context.MODE_PRIVATE)

    @Before
    @After
    fun clear() {
        prefs.edit().clear().commit()
    }

    @Test
    fun storedValueIsReadBackByAnotherInstance() {
        AndroidSecureStorage(context).putString("token", "abc123")

        assertEquals("abc123", AndroidSecureStorage(context).getString("token"))
    }

    @Test
    fun valueIsEncryptedAtRest() {
        AndroidSecureStorage(context).putString("token", "abc123")

        val raw = prefs.getString("token", null)
        assertNotEquals("abc123", raw)
        assertFalse(raw.orEmpty().contains("abc123"))
    }

    @Test
    fun removedValueIsAbsent() {
        val storage = AndroidSecureStorage(context)
        storage.putString("token", "abc123")

        storage.remove("token")

        assertNull(storage.getString("token"))
    }

    @Test
    fun unreadableValueIsDiscarded() {
        prefs.edit().putString("token", "bm90IGVuY3J5cHRlZCB3aXRoIG91ciBrZXk=").commit()

        assertNull(AndroidSecureStorage(context).getString("token"))
        assertFalse(prefs.contains("token"))
    }
}
