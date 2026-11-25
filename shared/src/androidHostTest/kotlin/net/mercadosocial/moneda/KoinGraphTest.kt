package net.mercadosocial.moneda

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.russhwolf.settings.Settings
import kotlinx.coroutines.CoroutineScope
import net.mercadosocial.moneda.features.push.domain.PushTopicsSync
import net.mercadosocial.moneda.migration.LegacyDataMigration
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify
import kotlin.test.Test

/** Fails when a definition needs a type that no module provides. */
@OptIn(KoinExperimentalAPI::class)
class KoinGraphTest {

    @Test
    fun allModulesResolve() {
        module {
            includes(appModule(AppConfig(isDebug = true)), dataModule, viewModelsModule, platformModule)
        }.verify(
            extraTypes = listOf(
                Context::class,                                // provided by androidContext() at start
                SavedStateHandle::class,                       // provided by the ViewModel store when created
            ),
            // Values passed explicitly inside these lambda definitions only, so a missing Boolean or Settings
            // binding anywhere else still fails. (Koin's verify always accepts String, e.g. ApiEndpoint's baseUrl.)
            injections = injectedParameters(
                definition<AppConfig>(Boolean::class),
                definition<LegacyDataMigration>(Settings::class),
                definition<PushTopicsSync>(CoroutineScope::class),
            ),
        )
    }
}
