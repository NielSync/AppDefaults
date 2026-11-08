package com.danimorph.appdefaults

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.danimorph.appdefaults.data.AppInfo
import com.danimorph.appdefaults.data.DefaultAppsRepository
import com.danimorph.appdefaults.data.RoleState
import com.danimorph.appdefaults.data.ThemeMode
import com.danimorph.appdefaults.data.ThemeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DefaultAppsRepository(application)
    private val themeSettings = ThemeSettings(application)

    private val _roles = MutableStateFlow<List<RoleState>>(emptyList())
    val roles: StateFlow<List<RoleState>> = _roles.asStateFlow()

    /** Non-null while the phone-app chooser dialog should be visible. */
    private val _dialerCandidates = MutableStateFlow<List<AppInfo>?>(null)
    val dialerCandidates: StateFlow<List<AppInfo>?> = _dialerCandidates.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = themeSettings.mode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            _roles.value = repository.readDefaults()
        }
    }

    fun requestDialerPicker() {
        viewModelScope.launch(Dispatchers.IO) {
            _dialerCandidates.value = repository.dialerCandidates()
        }
    }

    fun dismissDialerPicker() {
        _dialerCandidates.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { themeSettings.setMode(mode) }
    }
}
