package com.cemcakmak.hydrotracker.shortcuts

import android.content.Context
import android.content.Intent
import android.util.Log
import com.cemcakmak.hydrotracker.data.database.DatabaseInitializer
import com.cemcakmak.hydrotracker.data.models.ContainerPreset
import com.cemcakmak.hydrotracker.data.repository.UserRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles processing of app shortcut intents
 * Extracts preset information and logs water intake
 */
object ShortcutHandler {

    private const val TAG = "ShortcutHandler"

    /**
     * Process a shortcut intent and add water to the database
     * Should be called from MainActivity.onNewIntent() or onCreate()
     */
    fun handleShortcutIntent(
        intent: Intent,
        userRepository: UserRepository,
        context: Context
    ) {
        if (intent.action != AppShortcutManager.ACTION_QUICK_ADD_WATER) {
            return
        }

        val presetId = intent.getLongExtra(AppShortcutManager.EXTRA_PRESET_ID, 0)
        val presetName = intent.getStringExtra(AppShortcutManager.EXTRA_PRESET_NAME) ?: return
        val presetVolume = intent.getDoubleExtra(AppShortcutManager.EXTRA_PRESET_VOLUME, 0.0)

        Log.d(TAG, "📋 Processing shortcut: $presetName (${presetVolume}ml)")

        // Process the water intake asynchronously
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val waterRepository = DatabaseInitializer.getWaterIntakeRepository(
                    context = context,
                    userRepository = userRepository
                )

                val preset = ContainerPreset(
                    id = presetId,
                    name = presetName,
                    volume = presetVolume
                )

                val result = waterRepository.addWaterIntake(
                    amount = presetVolume,
                    containerPreset = preset,
                    note = "Added via app shortcut"
                )

                result.onSuccess {
                    Log.d(TAG, "✅ Water added from shortcut: ${presetVolume}ml")
                }

                result.onFailure { error ->
                    Log.e(TAG, "❌ Failed to add water from shortcut: ${error.message}", error)
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Error processing shortcut: ${e.message}", e)
            }
        }
    }

    /**
     * Check if the intent is a shortcut action
     */
    fun isShortcutIntent(intent: Intent): Boolean {
        return intent.action == AppShortcutManager.ACTION_QUICK_ADD_WATER
    }
}
