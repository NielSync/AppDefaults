package com.nielsync.defaultappswitcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/**
 * Reads the current default app for each switchable role and builds the
 * switch actions. Reading needs no permissions; switching always hands off
 * to a system picker or Settings page.
 */
class DefaultAppsRepository(private val context: Context) {

    private val packageManager: PackageManager get() = context.packageManager

    fun readDefaults(): List<RoleState> = listOf(
        state(DefaultRole.BROWSER, ::currentBrowser),
        state(DefaultRole.KEYBOARD, ::currentKeyboard),
        state(DefaultRole.ASSISTANT, ::currentAssistant),
        state(DefaultRole.HOME, ::currentHome),
        state(DefaultRole.SMS, ::currentSms),
        state(DefaultRole.PHONE, ::currentPhone),
    )

    /** Apps that can act as the dialer, for the in-app picker. */
    fun dialerCandidates(): List<AppInfo> =
        packageManager.queryIntentActivities(Intent(Intent.ACTION_DIAL), 0)
            .asSequence()
            .map { it.activityInfo.packageName }
            .distinct()
            .map { appInfo(it) }
            .sortedBy { it.label.lowercase() }
            .toList()

    private fun state(role: DefaultRole, resolver: () -> String?): RoleState {
        val pkg = runCatching(resolver).getOrNull()
        return RoleState(role, pkg, pkg?.let { appInfo(it) })
    }

    private fun appInfo(packageName: String): AppInfo = try {
        val info = packageManager.getApplicationInfo(packageName, 0)
        AppInfo(
            packageName = packageName,
            label = packageManager.getApplicationLabel(info).toString(),
            icon = info.loadIcon(packageManager).toBitmap(96, 96).asImageBitmap(),
        )
    } catch (_: Exception) {
        // Package hidden by visibility filtering: still show the raw name.
        AppInfo(packageName = packageName, label = packageName, icon = null)
    }

    /** The app that would handle `intent` by default; null when no default. */
    private fun resolvedDefault(intent: Intent): String? =
        packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
            ?.takeUnless { it == "android" } // resolver activity = no default set

    private fun currentBrowser(): String? =
        resolvedDefault(Intent(Intent.ACTION_VIEW, Uri.parse("http://example.com")))

    /**
     * Extracts the package name from a flattened component string
     * ("pkg/cls" or "pkg/.cls"). Falls back to the part before the slash —
     * some OEMs/uncommon assistants store package-only values that
     * [ComponentName.unflattenFromString] rejects, which made the card show
     * "Not set" even though a default was set.
     */
    private fun packageFromComponent(raw: String): String? =
        ComponentName.unflattenFromString(raw)?.packageName
            ?: raw.substringBefore('/').takeIf { it.isNotBlank() }

    private fun currentKeyboard(): String? =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.let(::packageFromComponent)

    private fun currentAssistant(): String? =
        Settings.Secure.getString(context.contentResolver, SETTING_VOICE_INTERACTION)
            ?.let(::packageFromComponent)

    private fun currentHome(): String? =
        resolvedDefault(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))

    private fun currentSms(): String? =
        Telephony.Sms.getDefaultSmsPackage(context)

    private fun currentPhone(): String? =
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage

    companion object {
        // Settings deep-link highlight hint (public constant lives in the
        // private `SettingsActivity`, so the literal is used here). Settings
        // highlights the matching Default-apps row when it matches a key.
        const val FRAGMENT_ARG_KEY = ":settings:fragment_args_key"

        private const val SETTING_VOICE_INTERACTION = "voice_interaction_service"

        fun allDefaultsIntent(): Intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)

        /** Default-apps settings page, scrolled/highlighted to one role. */
        fun defaultAppsIntent(highlightKey: String): Intent =
            allDefaultsIntent().putExtra(FRAGMENT_ARG_KEY, highlightKey)

        fun switchAction(role: DefaultRole): SwitchAction = when (role) {
            DefaultRole.KEYBOARD -> SwitchAction.ShowImePicker
            DefaultRole.PHONE -> SwitchAction.PickDialer
            DefaultRole.BROWSER -> SwitchAction.Launch(defaultAppsIntent("default_browser"))
            DefaultRole.HOME -> SwitchAction.Launch(Intent(Settings.ACTION_HOME_SETTINGS))
            DefaultRole.ASSISTANT -> SwitchAction.Launch(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
            DefaultRole.SMS -> SwitchAction.Launch(defaultAppsIntent("default_sms"))
        }
    }
}
