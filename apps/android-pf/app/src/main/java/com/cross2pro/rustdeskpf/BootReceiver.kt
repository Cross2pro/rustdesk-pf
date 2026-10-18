package com.cross2pro.rustdeskpf

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Restart the tunnel after reboot when the user enabled auto-start. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val prefs = Prefs(context)
        if (prefs.autoStartOnBoot && prefs.isConfigured()) {
            PfTunnelService.appendLog(context, "boot: auto-starting tunnel")
            PfTunnelService.start(context)
        }
    }
}
