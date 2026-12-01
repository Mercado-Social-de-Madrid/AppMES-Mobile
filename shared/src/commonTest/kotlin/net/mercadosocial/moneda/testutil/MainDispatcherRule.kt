package net.mercadosocial.moneda.testutil

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest

/**
 * Base class for ViewModel tests: viewModelScope runs on a test Main dispatcher.
 *
 * Set in the constructor, not in `@BeforeTest`: subclasses build their ViewModel in property initializers, which run
 * before `@BeforeTest`, and `viewModelScope` captures `Dispatchers.Main.immediate` when first used. On iOS that would be
 * the real main queue, which a blocked test never runs (no state is ever emitted); on the JVM it only hid the problem.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ViewModelTest {
    init {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()
}
