package com.nielsync.defaultappswitcher

import android.content.Intent
import android.os.Bundle
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.nielsync.defaultappswitcher.data.DefaultAppsRepository
import com.nielsync.defaultappswitcher.data.DefaultRole
import com.nielsync.defaultappswitcher.data.SwitchAction
import com.nielsync.defaultappswitcher.ui.AppScreen
import com.nielsync.defaultappswitcher.ui.theme.DefaultAppSwitcherTheme
import com.nielsync.defaultappswitcher.ui.theme.resolveDarkTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val darkTheme = resolveDarkTheme(themeMode)
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = systemBarStyle(darkTheme),
                    navigationBarStyle = systemBarStyle(darkTheme),
                )
            }
            DefaultAppSwitcherTheme(darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    AppScreen(
                        roles = viewModel.roles.collectAsState().value,
                        themeMode = themeMode,
                        dialerCandidates = viewModel.dialerCandidates.collectAsState().value,
                        onSwitch = ::handleSwitch,
                        onPickDialer = ::handleDialerPicked,
                        onDismissDialerDialog = viewModel::dismissDialerPicker,
                        onThemeModeChange = viewModel::setThemeMode,
                        onOpenAllDefaults = {
                            tryStart(DefaultAppsRepository.allDefaultsIntent())
                        },
                        onRefresh = viewModel::refresh,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Defaults may have changed in the system UI we just came back from.
        viewModel.refresh()
    }

    private fun handleSwitch(role: DefaultRole) {
        when (val action = DefaultAppsRepository.switchAction(role)) {
            is SwitchAction.Launch -> tryStart(action.intent)
            SwitchAction.ShowImePicker ->
                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showInputMethodPicker()
            SwitchAction.PickDialer -> viewModel.requestDialerPicker()
        }
    }

    private fun handleDialerPicked(packageName: String) {
        viewModel.dismissDialerPicker()
        @Suppress("DEPRECATION")
        val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
            .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
        if (!tryStart(intent)) {
            tryStart(DefaultAppsRepository.defaultAppsIntent("default_dialer"))
        }
    }

    private fun tryStart(intent: Intent): Boolean = runCatching {
        startActivity(intent)
        true
    }.getOrDefault(false)

    private fun systemBarStyle(dark: Boolean) =
        if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        else SystemBarStyle.light(
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
        )
}
