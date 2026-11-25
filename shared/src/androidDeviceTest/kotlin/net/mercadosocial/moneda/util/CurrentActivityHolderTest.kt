package net.mercadosocial.moneda.util

import android.app.Activity
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.runner.RunWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

/** Design D5 of `migrate-app-update`: only `ComponentActivity`s, forgotten when destroyed. */
@RunWith(AndroidJUnit4::class)
class CurrentActivityHolderTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val application = instrumentation.targetContext.applicationContext as Application
    private val holder = CurrentActivityHolder().also { it.register(application) }

    @AfterTest
    fun unregister() = application.unregisterActivityLifecycleCallbacks(holder)

    @Test
    fun aPlainActivityIsIgnored() {
        instrumentation.runOnMainSync { holder.onActivityResumed(Activity()) }    // as Play's dialog wrapper

        assertNull(holder.current)
    }

    @Test
    fun theResumedComponentActivityIsKeptAndForgottenWhenDestroyed() {
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        var launched: ComponentActivity? = null
        scenario.onActivity { launched = it }
        assertSame(launched, holder.current)

        instrumentation.runOnMainSync { holder.onActivityResumed(Activity()) }    // a plain one on top does not replace it
        assertSame(launched, holder.current)

        scenario.close()                                                           // destroyed
        assertNull(holder.current)
    }
}
