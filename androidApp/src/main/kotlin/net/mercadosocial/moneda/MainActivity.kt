package net.mercadosocial.moneda

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import net.mercadosocial.moneda.shared.navigation.DeepLinkHolder
import org.koin.android.ext.android.inject
import android.graphics.Color
import androidx.activity.SystemBarStyle

class MainActivity : ComponentActivity() {

    private val deepLinkHolder: DeepLinkHolder by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Legacy system bars: white status-bar icons (the app draws the purple_dark strip) and a black
        // navigation bar where the system still draws one (3-button navigation).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) intent?.dataString?.let(deepLinkHolder::onDeepLink)
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.dataString?.let(deepLinkHolder::onDeepLink)
    }
}
