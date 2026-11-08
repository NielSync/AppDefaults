package com.nielsync.defaultappswitcher.data

import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap

/** The switchable default roles the app covers. */
enum class DefaultRole(val title: String) {
    BROWSER("Browser app"),
    KEYBOARD("Keyboard"),
    ASSISTANT("Assistant"),
    HOME("Home app"),
    SMS("SMS app"),
    PHONE("Phone app"),
}

/** A resolved app (label + icon) for a package name. */
data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

/** Current state of one switchable role. */
data class RoleState(
    val role: DefaultRole,
    val packageName: String?,
    val info: AppInfo?,
)

/**
 * What happens when the user taps a role card. Android does not let
 * third-party apps silently change another app's default, so every switch
 * goes through a system picker/dialog or a Settings deep link.
 */
sealed interface SwitchAction {
    /** Start this intent (a Settings page or a system confirmation dialog). */
    data class Launch(val intent: Intent) : SwitchAction

    /** Show the system keyboard picker (one tap, no permission). */
    data object ShowImePicker : SwitchAction

    /** Show the in-app phone-app chooser, then the system confirm dialog. */
    data object PickDialer : SwitchAction
}
