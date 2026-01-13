package com.appventures.donotscroll.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.appventures.donotscroll.data.LimitSettings
import com.appventures.donotscroll.data.Prefs
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class FocusViewModel(app: Application): AndroidViewModel(app) {
    private val prefs = Prefs(app)

    val settings = prefs.settingsFlow().stateIn(
        viewModelScope, SharingStarted.Eagerly, LimitSettings()
    )

    fun updateSettings(new: LimitSettings) = viewModelScope.launch {
        prefs.saveSettings(new)
    }
}