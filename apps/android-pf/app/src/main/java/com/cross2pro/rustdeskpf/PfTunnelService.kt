package com.cross2pro.rustdeskpf

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Foreground service that keeps `rustdesk-pf connect` alive (Tailscale-style).
 * Moshi (or any SSH client) connects to 127.0.0.1:<localPort>.
 */
class PfTunnelService : Service() {
    private var process: Process? = null
    private val running = AtomicBoolean(false)
    private var readerThread: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val prefs = Prefs(this)
                if (!prefs.isConfigured()) {
                    appendLog(this, "config incomplete; not starting")
                    stopSelf()
                    return START_NOT_STICKY
                }
                startAsForeground(prefs)
                startTunnel(prefs)
            }
        }
        return START_STICKY
    }

    private fun startAsForeground(prefs: Prefs) {
        ensureChannel()
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, PfTunnelService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = "ID ${prefs.peerId} · 127.0.0.1:${prefs.localPort} → ${prefs.remoteHost}:${prefs.remotePort}"
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(open)
            .addAction(0, getString(R.string.stop), stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        setState(this, true, "starting…")
    }

    private fun startTunnel(prefs: Prefs) {
        if (!running.compareAndSet(false, true)) return
        thread(name = "rustdesk-pf-supervisor", isDaemon = true) {
            try {
                if (!NativeBinary.supportedAbi()) {
                    appendLog(this, "unsupported ABI (need arm64-v8a)")
                    setState(this, false, "unsupported ABI")
                    running.set(false)
                    return@thread
                }
                val bin = NativeBinary.resolve(this)
                if (!bin.exists()) {
                    appendLog(this, "native binary missing: ${bin.absolutePath}")
                    setState(this, false, "binary missing — rebuild APK with NDK binary")
                    running.set(false)
                    return@thread
                }
                val cfg = NativeBinary.ensureConfigDir(this)
                val mapping =
                    "127.0.0.1:${prefs.localPort}:${prefs.remoteHost}:${prefs.remotePort}"
                val args = mutableListOf(
                    bin.absolutePath,
                    "connect",
                    prefs.peerId,
                    "-L", mapping,
                    "--config", cfg.absolutePath,
                    "--server", prefs.server,
                    "--key", prefs.key,
                )
                if (prefs.relay.isNotBlank()) {
                    args += listOf("--relay", prefs.relay)
                }
                if (prefs.api.isNotBlank()) {
                    args += listOf("--api", prefs.api)
                }
                if (prefs.apiHost.isNotBlank()) {
                    args += listOf("--api-host", prefs.apiHost)
                }
                if (prefs.accountUser.isNotBlank()) {
                    args += listOf("--user", prefs.accountUser)
                }
                if (prefs.forceRelay) {
                    args += "--force-relay"
                }

                val pb = ProcessBuilder(args)
                    .directory(filesDir)
                    .redirectErrorStream(true)
                val env = pb.environment()
                NativeBinary.applyAndroidEnv(this, env)
                // Prefer env for secrets so they are less visible in /proc/*/cmdline.
                env["RUSTDESK_PF_PEER_PASSWORD"] = prefs.peerPassword
                if (prefs.accountPassword.isNotBlank()) {
                    env["RUSTDESK_PF_ACCOUNT_PASSWORD"] = prefs.accountPassword
                }
                env["RUST_LOG"] = "info"
                env["HOME"] = filesDir.absolutePath

                appendLog(this, "exec ${bin.name} connect ${prefs.peerId} -L $mapping")
                setState(this, true, "connecting…")
                val p = pb.start()
                process = p
                readerThread = thread(name = "rustdesk-pf-log", isDaemon = true) {
                    BufferedReader(InputStreamReader(p.inputStream)).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            val l = line ?: continue
                            appendLog(this@PfTunnelService, l)
                            if (l.contains("listening", ignoreCase = true) ||
                                l.contains("forward", ignoreCase = true) ||
                                l.contains("relay", ignoreCase = true) ||
                                l.contains("punch", ignoreCase = true)
                            ) {
                                setState(this@PfTunnelService, true, summarize(l, prefs))
                                updateNotification(prefs, summarize(l, prefs))
                            }
                        }
                    }
                }
                val code = p.waitFor()
                appendLog(this, "process exited code=$code")
                setState(this, false, "exited ($code)")
            } catch (e: Exception) {
                appendLog(this, "error: ${e.message}")
                setState(this, false, e.message ?: "error")
            } finally {
                running.set(false)
                process = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun summarize(line: String, prefs: Prefs): String {
        val short = if (line.length > 80) line.take(80) + "…" else line
        return "127.0.0.1:${prefs.localPort} · $short"
    }

    private fun updateNotification(prefs: Prefs, status: String) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(status)
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "peer ${prefs.peerId}\n127.0.0.1:${prefs.localPort} → ${prefs.remoteHost}:${prefs.remotePort}\n$status"
            ))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        nm.notify(NOTIF_ID, n)
    }

    private fun stopTunnel() {
        running.set(false)
        process?.let { p ->
            p.destroy()
            try {
                val exited = p.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)
                if (!exited) {
                    p.destroyForcibly()
                }
                Unit
            } catch (_: Exception) {
                p.destroyForcibly()
            }
        }
        process = null
        setState(this, false, "stopped")
        appendLog(this, "stopped by user")
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        ch.description = getString(R.string.channel_desc)
        nm.createNotificationChannel(ch)
    }

    companion object {
        const val ACTION_STOP = "com.cross2pro.rustdeskpf.STOP"
        const val ACTION_START = "com.cross2pro.rustdeskpf.START"
        private const val CHANNEL_ID = "pf_tunnel"
        private const val NOTIF_ID = 5201
        private const val STATE_PREFS = "pf_runtime"
        private const val LOG_FILE = "pf-tunnel.log"
        private const val MAX_LOG_BYTES = 256 * 1024

        fun start(context: Context) {
            val i = Intent(context, PfTunnelService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, i)
        }

        fun stop(context: Context) {
            val i = Intent(context, PfTunnelService::class.java).setAction(ACTION_STOP)
            context.startService(i)
        }

        fun setState(context: Context, running: Boolean, status: String) {
            context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("running", running)
                .putString("status", status)
                .putLong("updated_at", System.currentTimeMillis())
                .apply()
            context.sendBroadcast(Intent(ACTION_STATE_CHANGED).setPackage(context.packageName))
        }

        fun isRunning(context: Context): Boolean =
            context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
                .getBoolean("running", false)

        fun status(context: Context): String =
            context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
                .getString("status", "") ?: ""

        fun appendLog(context: Context, line: String) {
            try {
                val f = File(context.filesDir, LOG_FILE)
                f.appendText("${System.currentTimeMillis()} $line\n")
                if (f.length() > MAX_LOG_BYTES) {
                    val keep = f.readText().takeLast(MAX_LOG_BYTES / 2)
                    f.writeText(keep)
                }
            } catch (_: Exception) {
            }
        }

        fun readLog(context: Context, maxChars: Int = 8000): String {
            val f = File(context.filesDir, LOG_FILE)
            if (!f.exists()) return "(no log yet)"
            val t = f.readText()
            return if (t.length <= maxChars) t else t.takeLast(maxChars)
        }

        const val ACTION_STATE_CHANGED = "com.cross2pro.rustdeskpf.STATE"
    }
}
