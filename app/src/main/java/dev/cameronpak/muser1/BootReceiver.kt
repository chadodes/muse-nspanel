package dev.cameronpak.muser1

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/** Autostart preference, shared by the boot receiver and the device-controls menu. */
object Autostart {
    private const val PREFS = "autostart"
    private const val KEY = "enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, enabled).apply()
    }
}

/**
 * Launches Muse DeskPanel after boot so the panel comes up ready to talk
 * instead of sitting on the NSPanel home screen. DeskPanel runs Android 8.1,
 * which predates background-activity-start restrictions (API 29+), so a
 * direct startActivity from here is allowed; MainActivity is singleTask, so
 * this never stacks a duplicate.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != ACTION_QUICKBOOT_POWERON) return
        if (!Autostart.isEnabled(context)) {
            Log.i(TAG, "Boot received; autostart disabled, not launching")
            return
        }
        try {
            val launch = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(launch)
            Log.i(TAG, "Boot received; launched MainActivity")
        } catch (error: Exception) {
            Log.w(TAG, "Boot autostart failed", error)
        }
    }

    companion object {
        private const val TAG = "MuseDeskPanel"
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}
