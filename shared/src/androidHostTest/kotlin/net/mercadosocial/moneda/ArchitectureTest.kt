package net.mercadosocial.moneda

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

/** Hard rules of docs/architecture checked on the source code. */
class ArchitectureTest {

    private val commonMain = Konsist.scopeFromSourceSet("commonMain")          // only :shared has a commonMain
    private val allShared = Konsist.scopeFromModule("shared")

    @Test
    fun commonMainHasNoPlatformImports() {
        commonMain.imports.assertFalse { import ->
            listOf("android.", "java.", "platform.").any { import.name.startsWith(it) }
        }
    }

    @Test
    fun packageMatchesFolder() {
        allShared.packages.assertTrue { it.hasMatchingPath }
    }

    @Test
    fun uiNeverTouchesDtosOrEntities() {
        commonMain.files
            .filter { file -> file.packagee?.name?.contains(".ui") == true }
            .flatMap { it.imports }
            .assertFalse { import ->
                val name = import.name.substringAfterLast('.')
                name.endsWith("Response") || name.endsWith("Request") || name.endsWith("Entity")
            }
    }

    @Test
    fun onlyMaterial3Components() {
        allShared.imports.assertFalse { import ->
            import.name.startsWith("androidx.compose.material.") && !import.name.startsWith("androidx.compose.material.icons.")
        }
    }

    @Test
    fun layerNamingConventions() {
        commonMain.classes().withNameEndingWith("RemoteDS", "Repository", "CacheDS", "Dao")
            .assertTrue { it.resideInPackage("..data..") }
        commonMain.interfaces().withNameEndingWith("Dao")
            .assertTrue { it.resideInPackage("..data..") || it.resideInPackage("..database..") }   // BaseDao
        commonMain.classes().withNameEndingWith("UseCase")
            .assertTrue { it.resideInPackage("..domain..") }
        commonMain.classes().withNameEndingWith("ViewModel")
            .assertTrue { it.resideInPackage("..ui..") || it.resideInPackage("..shared.navigation..") }
    }

    /** Spec `visual-style`, "Light theme only": the app never follows the system's dark mode (no dark theme yet). */
    @Test
    fun themeIgnoresTheSystemDarkMode() {
        commonMain.imports.assertFalse { it.name == "androidx.compose.foundation.isSystemInDarkTheme" }
        commonMain.files.assertFalse { it.text.contains("darkColorScheme(") }
    }
}
