package com.cross2pro.rustdeskpf

import android.content.Context
import android.os.Build
import android.system.Os
import java.io.File
import java.io.FileOutputStream

/**
 * Locates or extracts the rustdesk-pf CLI for the current ABI.
 *
 * Preferred: packaged as jniLibs/arm64-v8a/librustdesk_pf.so (Android extracts it to
 * nativeLibraryDir and marks it executable). Fallback: copy from assets/bin/.
 */
object NativeBinary {
    const val LIB_NAME = "librustdesk_pf.so"
    const val ASSET_NAME = "bin/rustdesk-pf-aarch64"

    fun resolve(context: Context): File {
        val fromJni = File(context.applicationInfo.nativeLibraryDir, LIB_NAME)
        if (fromJni.canExecute() || fromJni.exists()) {
            return fromJni
        }
        val dest = File(context.filesDir, "rustdesk-pf")
        if (!dest.exists() || dest.length() == 0L) {
            context.assets.open(ASSET_NAME).use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            dest.setExecutable(true, true)
        }
        return dest
    }

    fun supportedAbi(): Boolean {
        return Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }
    }

    fun ensureConfigDir(context: Context): File {
        val dir = File(context.filesDir, "rustdesk-pf-config")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /** Optional: set APP-related env that some RustDesk paths honor on Android. */
    fun applyAndroidEnv(context: Context, env: MutableMap<String, String>) {
        val cfg = ensureConfigDir(context)
        env["HOME"] = context.filesDir.absolutePath
        env["XDG_CONFIG_HOME"] = cfg.parentFile?.absolutePath ?: context.filesDir.absolutePath
        // Match setup.rs --config semantics; APP_DIR is also used when target_os=android.
        try {
            Os.setenv("HOME", context.filesDir.absolutePath, true)
        } catch (_: Throwable) {
            // ignore on older devices
        }
    }
}
