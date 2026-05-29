package com.cemcakmak.hydrotracker.shortcuts

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import androidx.annotation.RequiresApi
import com.cemcakmak.hydrotracker.MainActivity
import com.cemcakmak.hydrotracker.R
import com.cemcakmak.hydrotracker.data.models.ContainerPreset

/**
 * Manages dynamic app shortcuts for HydroTracker
 * Syncs shortcuts with container presets and updates them when presets change
 *
 * Requirements:
 * - Android 7.1+ (API 25+) for dynamic shortcuts
 * - Shortcuts created from the most common/recent container presets
 * - Max 5 shortcuts supported by Android
 */
class AppShortcutManager(private val context: Context) {

    companion object {
        private const val TAG = "AppShortcutManager"
        private const val MAX_SHORTCUTS = 5
        const val ACTION_QUICK_ADD_WATER = "com.cemcakmak.hydrotracker.QUICK_ADD_WATER_SHORTCUT"
        const val EXTRA_PRESET_ID = "preset_id"
        const val EXTRA_PRESET_NAME = "preset_name"
        const val EXTRA_PRESET_VOLUME = "preset_volume"
    }

    private val shortcutManager by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            context.getSystemService(ShortcutManager::class.java)
        } else {
            null
        }
    }

    /**
     * Update shortcuts based on current container presets
     * Should be called when presets are modified, added, or deleted
     */
    fun updateShortcuts(presets: List<ContainerPreset>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1 || shortcutManager == null) {
            return
        }

        try {
            val shortcuts = buildShortcuts(presets.take(MAX_SHORTCUTS))
            shortcutManager?.dynamicShortcuts = shortcuts
            android.util.Log.d(TAG, "✅ Updated ${shortcuts.size} shortcuts")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "❌ Failed to update shortcuts: ${e.message}", e)
        }
    }

    /**
     * Build ShortcutInfo objects from container presets
     */
    @RequiresApi(Build.VERSION_CODES.N_MR1)
    private fun buildShortcuts(presets: List<ContainerPreset>): List<ShortcutInfo> {
        return presets.mapIndexed { index, preset ->
            buildShortcut(preset, index)
        }
    }

    /**
     * Build a single ShortcutInfo from a container preset
     */
    @RequiresApi(Build.VERSION_CODES.N_MR1)
    private fun buildShortcut(preset: ContainerPreset, index: Int): ShortcutInfo {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_QUICK_ADD_WATER
            putExtra(EXTRA_PRESET_ID, preset.id)
            putExtra(EXTRA_PRESET_NAME, preset.name)
            putExtra(EXTRA_PRESET_VOLUME, preset.volume)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        // Get the appropriate icon for this preset
        val iconDrawableId = getShortcutIconForPreset(preset)

        val shortcutBuilder = ShortcutInfo.Builder(context, "shortcut_${preset.id}")
            .setShortLabel(preset.name)
            .setLongLabel("Log ${preset.getFormattedVolume()} of water")
            .setIcon(Icon.createWithResource(context, iconDrawableId))
            .setIntent(intent)
            .setRank(index)

        return shortcutBuilder.build()
    }

    /**
     * Get appropriate drawable resource ID for shortcut icon based on preset volume
     * Falls back to water drop icon if mapping fails
     */
    private fun getShortcutIconForPreset(preset: ContainerPreset): Int {
        return when {
            preset.iconRes != null -> preset.iconRes!!
            preset.volume <= 100 -> R.drawable.water_loss
            preset.volume <= 200 -> R.drawable.water_medium
            preset.volume <= 400 -> R.drawable.water_full
            preset.volume <= 750 -> R.drawable.water_bottle
            else -> R.drawable.water_bottle_large
        }
    }

    /**
     * Clear all dynamic shortcuts
     */
    fun clearShortcuts() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1 || shortcutManager == null) {
            return
        }

        try {
            shortcutManager?.removeAllDynamicShortcuts()
            android.util.Log.d(TAG, "✅ Cleared all shortcuts")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "❌ Failed to clear shortcuts: ${e.message}", e)
        }
    }

    /**
     * Check if app shortcuts are supported on this device
     */
    fun isShortcutsSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && shortcutManager != null
    }
}
