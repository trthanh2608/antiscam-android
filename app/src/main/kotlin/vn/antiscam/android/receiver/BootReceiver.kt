package vn.antiscam.android.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import vn.antiscam.android.service.ProtectionForegroundService

/**
 * Restarts ProtectionForegroundService automatically after device reboot.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            ProtectionForegroundService.startSafely(context)
        }
    }
}
