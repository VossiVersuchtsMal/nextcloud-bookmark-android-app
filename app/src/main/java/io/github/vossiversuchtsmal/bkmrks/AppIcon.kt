package io.github.vossiversuchtsmal.bkmrks

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
import android.content.pm.PackageManager.DONT_KILL_APP
import android.os.Build
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import io.github.vossiversuchtsmal.bkmrks.ui.theme.ColorProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The launcher icon follows the color profile. Android has no icon that changes; instead the
 * manifest has one launcher entry per profile, and only one of them is switched on.
 */
object AppIcon {

    private const val NAMESPACE = "io.github.vossiversuchtsmal.bkmrks"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Named in AndroidManifest.xml
    private fun entryName(profile: ColorProfile) = when (profile) {
        ColorProfile.EMBER  -> "MainActivity"
        ColorProfile.LAGOON -> "LagoonIcon"
        ColorProfile.VIOLET -> "VioletIcon"
    }

    fun update(context: Context, preferences: AppPreferences) {
        scope.launch { show(context, preferences.colorProfile.first()) }
    }

    @Synchronized
    fun show(context: Context, profile: ColorProfile) {
        val packages = context.packageManager
        // The new entry comes first, so that there is never a moment without an icon
        val changes = ColorProfile.entries.sortedByDescending { it == profile }
            .map { entry(context, it) to (it == profile) }
            .filter { (entry, on) -> isOn(packages, entry) != on }
        if (changes.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packages.setComponentEnabledSettings(changes.map { (entry, on) ->
                PackageManager.ComponentEnabledSetting(entry, state(on), DONT_KILL_APP)
            })
        } else {
            changes.forEach { (entry, on) ->
                packages.setComponentEnabledSetting(entry, state(on), DONT_KILL_APP)
            }
        }
    }

    private fun entry(context: Context, profile: ColorProfile) =
        ComponentName(context.packageName, "$NAMESPACE.${entryName(profile)}")

    private fun state(on: Boolean) =
        if (on) COMPONENT_ENABLED_STATE_ENABLED else COMPONENT_ENABLED_STATE_DISABLED

    /** Without a setting the manifest counts, where only the Ember entry is on. */
    private fun isOn(packages: PackageManager, entry: ComponentName) =
        when (packages.getComponentEnabledSetting(entry)) {
            COMPONENT_ENABLED_STATE_ENABLED  -> true
            COMPONENT_ENABLED_STATE_DISABLED -> false
            else                             -> entry.className.endsWith(".MainActivity")
        }
}
