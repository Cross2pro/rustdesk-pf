#!/usr/bin/env bash
# Cross-compile rustdesk-pf for aarch64-linux-android and stage it into the APK jniLibs.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
APP="$(cd "$(dirname "$0")/.." && pwd)"
ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
NDK_VERSION="${NDK_VERSION:-26.3.11579264}"
NDK="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/$NDK_VERSION}"
API="${ANDROID_API:-24}"
TARGET=aarch64-linux-android
HOST_TAG=linux-x86_64
TOOLCHAIN="$NDK/toolchains/llvm/prebuilt/$HOST_TAG"
CC="$TOOLCHAIN/bin/${TARGET}${API}-clang"
CXX="$TOOLCHAIN/bin/${TARGET}${API}-clang++"
AR="$TOOLCHAIN/bin/llvm-ar"
RANLIB="$TOOLCHAIN/bin/llvm-ranlib"

if [[ ! -x "$CC" ]]; then
  echo "ERROR: NDK clang not found at $CC" >&2
  echo "Install with: sdkmanager --sdk_root=\$ANDROID_HOME \"ndk;$NDK_VERSION\"" >&2
  exit 1
fi

# Prefer rustup toolchain if present
if [[ -f "$HOME/.cargo/env" ]]; then
  # shellcheck disable=SC1091
  source "$HOME/.cargo/env"
fi

rustup target add "$TARGET" >/dev/null 2>&1 || true

export ANDROID_NDK_HOME="$NDK"
export CC_aarch64_linux_android="$CC"
export CXX_aarch64_linux_android="$CXX"
export AR_aarch64_linux_android="$AR"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$CC"
export OPENSSL_STATIC=1
# openssl-sys vendored build
export CFLAGS_aarch64_linux_android="-D__ANDROID_API__=${API}"
export PATH="$TOOLCHAIN/bin:$PATH"

cd "$ROOT"
echo "==> cargo build -p rustdesk-pf --release --target $TARGET (API $API)"
# Low parallelism to reduce OOM on openssl
cargo build -p rustdesk-pf --release --target "$TARGET" -j 2

BIN="$ROOT/target/$TARGET/release/rustdesk-pf"
if [[ ! -f "$BIN" ]]; then
  echo "ERROR: binary not produced at $BIN" >&2
  exit 1
fi

OUT_JNI="$APP/app/src/main/jniLibs/arm64-v8a"
OUT_ASSET="$APP/app/src/main/assets/bin"
mkdir -p "$OUT_JNI" "$OUT_ASSET"
# Package as lib*.so so PackageManager extracts it executable under nativeLibraryDir
cp -f "$BIN" "$OUT_JNI/librustdesk_pf.so"
cp -f "$BIN" "$OUT_ASSET/rustdesk-pf-aarch64"
chmod +x "$OUT_JNI/librustdesk_pf.so" "$OUT_ASSET/rustdesk-pf-aarch64"

# Also stage a Termux-friendly copy under dist/
DIST="$ROOT/dist/android"
mkdir -p "$DIST"
cp -f "$BIN" "$DIST/rustdesk-pf-aarch64-linux-android"
(
  cd "$DIST"
  sha256sum rustdesk-pf-aarch64-linux-android > sha256sums.txt
)
ls -lh "$OUT_JNI/librustdesk_pf.so" "$DIST/rustdesk-pf-aarch64-linux-android"
echo "OK: native binary staged for APK + Termux"
