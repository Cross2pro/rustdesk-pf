package com.cross2pro.rustdeskpf

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.cross2pro.rustdeskpf.databinding.ActivityMainBinding

/**
 * Minimal config UI for Moshi-oriented port forward.
 * Moshi Host = 127.0.0.1, Port = local listen port.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: Prefs

    private val notifPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* ignore */ }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshStatus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = Prefs(this)
        loadFields()
        binding.btnSave.setOnClickListener { saveFields(); toast(getString(R.string.saved)) }
        binding.btnToggle.setOnClickListener { toggle() }
        binding.btnBattery.setOnClickListener { requestBatteryExemption() }
        binding.btnRefreshLog.setOnClickListener { refreshLog() }
        if (Build.VERSION.SDK_INT >= 33) {
            notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        refreshStatus()
        refreshLog()
    }

    override fun onResume() {
        super.onResume()
        ContextCompat.registerReceiver(
            this,
            stateReceiver,
            IntentFilter(PfTunnelService.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        refreshStatus()
        refreshLog()
    }

    override fun onPause() {
        try {
            unregisterReceiver(stateReceiver)
        } catch (_: Exception) {
        }
        super.onPause()
    }

    private fun loadFields() {
        binding.etServer.setText(prefs.server)
        binding.etKey.setText(prefs.key)
        binding.etRelay.setText(prefs.relay)
        binding.etApi.setText(prefs.api)
        binding.etApiHost.setText(prefs.apiHost)
        binding.etUser.setText(prefs.accountUser)
        binding.etAccountPassword.setText(prefs.accountPassword)
        binding.etPeerId.setText(prefs.peerId)
        binding.etPeerPassword.setText(prefs.peerPassword)
        binding.etLocalPort.setText(prefs.localPort.toString())
        binding.etRemoteHost.setText(prefs.remoteHost)
        binding.etRemotePort.setText(prefs.remotePort.toString())
        binding.cbForceRelay.isChecked = prefs.forceRelay
        binding.cbAutoBoot.isChecked = prefs.autoStartOnBoot
    }

    private fun saveFields() {
        prefs.server = binding.etServer.text?.toString().orEmpty()
        prefs.key = binding.etKey.text?.toString().orEmpty()
        prefs.relay = binding.etRelay.text?.toString().orEmpty()
        prefs.api = binding.etApi.text?.toString().orEmpty()
        prefs.apiHost = binding.etApiHost.text?.toString().orEmpty()
        prefs.accountUser = binding.etUser.text?.toString().orEmpty()
        prefs.accountPassword = binding.etAccountPassword.text?.toString().orEmpty()
        prefs.peerId = binding.etPeerId.text?.toString().orEmpty()
        prefs.peerPassword = binding.etPeerPassword.text?.toString().orEmpty()
        prefs.localPort = binding.etLocalPort.text?.toString()?.toIntOrNull() ?: 2222
        prefs.remoteHost = binding.etRemoteHost.text?.toString().orEmpty()
        prefs.remotePort = binding.etRemotePort.text?.toString()?.toIntOrNull() ?: 22
        prefs.forceRelay = binding.cbForceRelay.isChecked
        prefs.autoStartOnBoot = binding.cbAutoBoot.isChecked
    }

    private fun toggle() {
        saveFields()
        if (PfTunnelService.isRunning(this)) {
            PfTunnelService.stop(this)
            toast(getString(R.string.stopping))
        } else {
            if (!prefs.isConfigured()) {
                toast(getString(R.string.config_incomplete))
                return
            }
            if (!NativeBinary.supportedAbi()) {
                toast(getString(R.string.need_arm64))
                return
            }
            val bin = try {
                NativeBinary.resolve(this)
            } catch (e: Exception) {
                toast("binary: ${e.message}")
                return
            }
            if (!bin.exists()) {
                toast(getString(R.string.binary_missing))
                return
            }
            PfTunnelService.start(this)
            toast(getString(R.string.starting))
        }
        binding.root.postDelayed({ refreshStatus(); refreshLog() }, 800)
    }

    private fun refreshStatus() {
        val running = PfTunnelService.isRunning(this)
        val status = PfTunnelService.status(this).ifBlank {
            if (running) "running" else "stopped"
        }
        binding.tvStatus.text = getString(
            R.string.status_line,
            if (running) getString(R.string.running) else getString(R.string.stopped),
            status
        )
        binding.tvMoshiHint.text = getString(
            R.string.moshi_hint,
            prefs.localPort.coerceAtLeast(1024)
        )
        binding.btnToggle.text = if (running) getString(R.string.stop) else getString(R.string.start)
    }

    private fun refreshLog() {
        binding.tvLog.text = PfTunnelService.readLog(this)
    }

    private fun requestBatteryExemption() {
        val pm = getSystemService(PowerManager::class.java) ?: return
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            toast(getString(R.string.battery_ok))
            return
        }
        try {
            val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(i)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
