package net.mercadosocial.moneda.util

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import java.lang.ref.WeakReference

/**
 * The app's last resumed `ComponentActivity`, for platform services that need an `Activity` (Play's in-app update
 * flows, design D5 of `migrate-app-update`). `MesApp` registers it as lifecycle callbacks. It ignores plain
 * `Activity`s, such as the dialog wrapper Play runs in the app's process, keeps only a weak reference, and forgets the
 * activity when it is destroyed.
 */
class CurrentActivityHolder : Application.ActivityLifecycleCallbacks {

    private var activity: WeakReference<ComponentActivity>? = null

    val current: ComponentActivity? get() = activity?.get()

    fun register(application: Application) = application.registerActivityLifecycleCallbacks(this)

    override fun onActivityResumed(activity: Activity) {
        if (activity is ComponentActivity) this.activity = WeakReference(activity)
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (this.activity?.get() === activity) this.activity = null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
