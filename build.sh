#!/usr/bin/env bash
set -euo pipefail

# ==============================================================================
# Nexora Downloader - Script automatizado de compilación (Linux / Termux ARM64)
# Uso:
#   ./build.sh debug     -> Genera APK Debug
#   ./build.sh release   -> Genera APK Release optimizada con R8 (por defecto)
# ==============================================================================

BUILD_TYPE="${1:-release}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=============================================="
echo "  Nexora Downloader v1.0.0 - Compilación ($BUILD_TYPE)"
echo "=============================================="

# 1. Verificar JDK 17
if ! command -v java >/dev/null 2>&1; then
    echo "Error: No se encontró Java. Instala OpenJDK 17 (apt install openjdk-17-jdk)." >&2
    exit 1
fi

JAVA_VER=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}')
echo "[OK] Java detectado: $JAVA_VER"

# 2. Verificar ANDROID_HOME / ANDROID_SDK_ROOT
SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK_DIR" ]; then
    for candidate in "$HOME/Android/Sdk" "$HOME/android-sdk" "/opt/android-sdk"; do
        if [ -d "$candidate" ]; then
            SDK_DIR="$candidate"
            break
        fi
    done
fi

if [ -z "$SDK_DIR" ] || [ ! -d "$SDK_DIR" ]; then
    echo "Error: ANDROID_HOME no está configurado o no existe." >&2
    echo "Configura: export ANDROID_HOME=\$HOME/android-sdk" >&2
    exit 1
fi

export ANDROID_HOME="$SDK_DIR"
export ANDROID_SDK_ROOT="$SDK_DIR"
echo "[OK] Android SDK: $ANDROID_HOME"

# Crear local.properties si no existe
if [ ! -f "local.properties" ]; then
    echo "sdk.dir=$ANDROID_HOME" > local.properties
    echo "[OK] local.properties generado."
fi

# 3. Detección de arquitectura ARM64 (Termux / Ubuntu ARM64)
ARCH="$(uname -m)"
EXTRA_GRADLE_ARGS=()

if [ "$ARCH" = "aarch64" ] || [ "$ARCH" = "arm64" ]; then
    echo "[INFO] Arquitectura ARM64 detectada ($ARCH)."
    AAPT2_ARM64=""
    for bin in "$(command -v aapt2 2>/dev/null || true)" "/usr/bin/aapt2" "$HOME/.local/bin/aapt2" "/data/data/com.termux/files/usr/bin/aapt2"; do
        if [ -n "$bin" ] && [ -x "$bin" ]; then
            AAPT2_ARM64="$bin"
            break
        fi
    done

    if [ -n "$AAPT2_ARM64" ]; then
        echo "[OK] Usando aapt2 nativo ARM64: $AAPT2_ARM64"
        EXTRA_GRADLE_ARGS+=("-Pandroid.aapt2FromMavenOverride=$AAPT2_ARM64")
    else
        echo "[ADVERTENCIA] No se encontró un binario nativo ARM64 de aapt2."
        echo "Google solo distribuye aapt2 para x86_64. En Termux/Ubuntu ARM64 instala aapt2 nativo"
        echo "o utiliza GitHub Actions (.github/workflows/build-apk.yml) para compilar sin limitaciones."
    fi
fi

chmod +x ./gradlew

echo "[1/2] Ejecutando pruebas unitarias..."
./gradlew testDebugUnitTest "${EXTRA_GRADLE_ARGS[@]}"

if [ "$BUILD_TYPE" = "debug" ]; then
    echo "[2/2] Compilando APK Debug..."
    ./gradlew assembleDebug "${EXTRA_GRADLE_ARGS[@]}"
    APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
else
    echo "[2/2] Compilando APK Release (R8 minificado)..."
    ./gradlew assembleRelease "${EXTRA_GRADLE_ARGS[@]}"
    APK_PATH="app/build/outputs/apk/release/app-release.apk"
fi

echo "=============================================="
if [ -f "$APK_PATH" ]; then
    echo "[LISTO] APK generada en: $SCRIPT_DIR/$APK_PATH"
else
    echo "[LISTO] Compilación completada. Revisa app/build/outputs/apk/"
fi
echo "=============================================="
