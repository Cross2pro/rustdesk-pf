# rustdesk-pf Android (thin APK)

Lightweight Android front-end for **rustdesk-pf connect** (TCP port forward only).
No remote desktop UI. Designed so [Moshi](https://github.com/niruto/mosh) / any SSH
client can use `Host=127.0.0.1` and a local listen port.

## Architecture

| Layer | Role |
|---|---|
| Kotlin UI | Save server / key / peer ID / passwords; start/stop |
| Foreground Service | Tailscale-style keep-alive + notification |
| `librustdesk_pf.so` | Same CLI as desktop `rustdesk-pf connect` (subprocess) |

Hole punch first; automatic relay (hbbr) on failure. Optional **Force relay**.

## Build requirements

- JDK 17+ (tested with OpenJDK 21)
- Android SDK platform 34 + build-tools 34
- Android NDK `26.3.11579264` (or set `NDK_VERSION`)
- Rust 1.85+ with `aarch64-linux-android` target (`rustup target add aarch64-linux-android`)
- `perl` + `make` (OpenSSL vendored)

```bash
export ANDROID_HOME=/opt/android-sdk
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$HOME/.cargo/bin:$PATH"

# 1) native CLI for arm64-v8a
apps/android-pf/scripts/build-native-android.sh

# 2) APK
apps/android-pf/scripts/build-apk.sh          # debug
# apps/android-pf/scripts/build-apk.sh assembleRelease
```

Outputs:

- `app/build/outputs/apk/debug/app-debug.apk`
- `dist/android/rustdesk-pf-aarch64-linux-android` (Termux / adb push fallback)

## Install & Moshi

See [docs/android-moshi.md](../../docs/android-moshi.md).

## Gaps / known limits

- **arm64-v8a only** in v0.1.0-pre (most modern phones).
- Carrier-grade NAT may force relay; expect higher latency than LAN punch.
- OEMs kill background apps — use the in-app “Disable battery optimization” button and keep the notification.
- Executing a packaged ELF via `ProcessBuilder` needs the binary present under `jniLibs` or `assets/bin`. Some OEMs may restrict exec from app data; `nativeLibraryDir` is preferred.
- Release signing: debug keystore only until you add your own keystore (not in repo).

## Privacy

Do **not** commit real server addresses, public keys, or passwords. UI fields start empty; use your private env file as the source of truth.
