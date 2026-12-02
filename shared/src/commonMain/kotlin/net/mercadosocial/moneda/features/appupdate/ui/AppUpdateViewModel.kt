package net.mercadosocial.moneda.features.appupdate.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.mercadosocial.moneda.features.appupdate.data.AppUpdateRepository
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateBanner

/** The home screen's update banner (design D3). The repository asks the store once per process. */
class AppUpdateViewModel(
    private val repository: AppUpdateRepository,
) : ViewModel() {

    val state: StateFlow<UiState> = repository.banner
        .map { UiState(banner = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    data class UiState(val banner: AppUpdateBanner = AppUpdateBanner.Hidden)

    init {
        viewModelScope.launch { repository.checkOnce() }
    }

    fun onUpdate() = repository.startUpdate()

    fun onRestart() = repository.completeUpdate()

    /** The update banner remembers its version; the "downloaded" one hides only for this run. */
    fun onClose() {
        when (val banner = state.value.banner) {
            is AppUpdateBanner.Available -> repository.dismiss(banner.version)
            AppUpdateBanner.Downloaded -> repository.closeForThisRun()
            AppUpdateBanner.Hidden -> Unit
        }
    }

    fun onResumed() = repository.onResumed()
}
