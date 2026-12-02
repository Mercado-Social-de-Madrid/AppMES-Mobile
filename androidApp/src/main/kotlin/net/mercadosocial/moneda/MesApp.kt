package net.mercadosocial.moneda

import android.app.Application
import android.content.pm.ApplicationInfo
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import net.mercadosocial.moneda.features.push.data.AndroidPushSetup
import net.mercadosocial.moneda.migration.LegacyDataMigration
import net.mercadosocial.moneda.util.CurrentActivityHolder
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.logger.Level

class MesApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        Logger.setMinSeverity(if (isDebug) Severity.Debug else Severity.Warn)
        val koin = initKoin(AppConfig(isDebug = isDebug)) {
            androidLogger(if (isDebug) Level.DEBUG else Level.ERROR)
            androidContext(this@MesApp)
        }.koin
        koin.get<LegacyDataMigration>().migrate()      // before any screen reads the selected node
        koin.get<CurrentActivityHolder>().register(this)   // the Activity for Play's in-app update flows (U18)
        // Push notifications (U17): the channel, KMPNotifier with Firebase and its listeners.
        koin.get<AndroidPushSetup>().start(R.drawable.ic_notification, R.color.notification_color)
    }
}
