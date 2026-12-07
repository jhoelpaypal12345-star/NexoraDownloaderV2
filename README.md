# Nexora Downloader (v1.0.0)

**Nexora Downloader** (`com.nexora.downloader`) es una aplicación independiente, moderna, ligera y 100 % gratuita para **Android TV, Google TV y Fire TV basado en Android** (desde Android 7.0 / API 24 hasta Android 15 / API 35).

Diseñada desde cero como alternativa profesional y superior a *Downloader by AFTVnews*, sin publicidad, sin suscripciones, sin cuentas, sin Firebase y sin rastreadores.

---

## Características principales

- **Resolución de códigos AFTVnews**: Detecta automáticamente si el usuario introduce un código numérico (4–9 dígitos) o una URL directa. Resuelve `https://go.aftvnews.com/CODIGO` soportando tanto redirecciones HTTP 301/302 como páginas intermedias HTML (`meta refresh` / redirección respetando el temporizador del servicio).
- **Motor de descargas avanzado (OkHttp + Coroutines + Foreground Service)**:
  - Hasta **10 descargas simultáneas** configurables (1–10).
  - **Pausar, reanudar y cancelar** descargas con soporte **HTTP Range** (`Range: bytes=X-` / `206 Partial Content`) y archivos temporales `.part`.
  - **Reintentos automáticos** con espera exponencial ante cortes de red.
  - Descargas en segundo plano mediante `DownloadForegroundService` (`dataSync`).
  - Métricas en tiempo real: velocidad (KB/s o MB/s), porcentaje, tamaño descargado/total y tiempo restante estimado (ETA).
- **Navegador web integrado (WebView)**:
  - Controles pensados para control remoto (Atrás, Adelante, Recargar, Inicio, barra de direcciones, desplazamiento vertical con D-Pad y guardar favoritos).
  - Detección automática de enlaces descargables (APK, ZIP, PDF, RAR, 7Z, MP4, etc.) y captura mediante `DownloadListener`.
  - Validación estricta de certificados HTTPS (`onReceivedSslError` cancela certificados inválidos).
- **Instalador seguro de APK**:
  - Usa `FileProvider` y el **instalador oficial de Android** (`Intent.ACTION_VIEW`).
  - Muestra siempre un diálogo de advertencia de seguridad antes de instalar.
  - Nunca instala silenciosamente ni ejecuta archivos de forma automática.
- **Diseño original optimizado para TV (720p, 1080p y 4K)**:
  - Tema claro elegante por defecto (*Frost Horizon*) y tema oscuro opcional (*Obsidian Pulse*).
  - Tarjetas con Glassmorphism moderado, tipografía de alta legibilidad a distancia e indicadores de foco D-Pad claramente visibles.
  - Teclado numérico integrado para introducir códigos AFTVnews directamente con el control remoto.
  - Menú lateral con 7 secciones: **Inicio**, **Navegador**, **Descargas**, **Archivos**, **Historial**, **Favoritos** y **Configuración**.

---

## Arquitectura técnica

| Capa | Tecnología |
| :--- | :--- |
| Lenguaje | Kotlin 2.0.21 |
| Interfaz TV | Jetpack Compose (BOM `2024.12.01`) + `androidx.tv:tv-material:1.0.0` + Material 3 |
| Patrón | MVVM (`MainViewModel` + `StateFlow` + `AppContainer` ligero sin overhead de reflexión) |
| Red y descargas | OkHttp `4.12.0` + Kotlin Coroutines `1.9.0` |
| Base de datos local | Room `2.6.1` con KSP `2.0.21-1.0.28` |
| Preferencias | Jetpack DataStore Preferences `1.1.1` |
| Compilación | Gradle Kotlin DSL `8.10.2` + AGP `8.7.3` + JDK 17 + R8 (`minifyEnabled` y `shrinkResources`) |
| Compatibilidad | `minSdk 24` (Android 7.0) · `targetSdk 35` · ARM, ARM64 y emuladores |

---

## Compilación rápida en PC (Linux / macOS / Windows)

Requisitos: **JDK 17** y **Android SDK (API 35)** con `ANDROID_HOME` configurado.

```bash
chmod +x build.sh gradlew
./build.sh release   # o ./build.sh debug
```

La APK generada quedará en:
- Release: `app/build/outputs/apk/release/app-release.apk`
- Debug: `app/build/outputs/apk/debug/app-debug.apk`

---

## Compilación desde Android (Termux + Ubuntu ARM64)

### Limitación técnica importante del Android SDK en ARM64

Google distribuye oficialmente los binarios de `Android SDK Build-Tools` (especialmente **`aapt2`**, encargado de compilar recursos XML) **únicamente para arquitectura `x86_64`** en Linux. Por ello, si intentas ejecutar Gradle en un teléfono Android ARM64 (`aarch64`) usando solo los `build-tools` oficiales de Google, la compilación fallará con `Exec format error` al invocar `aapt2`.

Existen **dos soluciones funcionales**:

### Opción A (Recomendada y 100 % fiable): Compilación automática gratuita en GitHub Actions

El proyecto incluye `.github/workflows/build-apk.yml` ya configurado. No necesitas SDK local ni emulación en tu teléfono:

1. Crea un repositorio en GitHub (puede ser privado).
2. Sube el contenido de `NexoraDownloader` (desde Termux con `git push` o desde el navegador).
3. Ve a la pestaña **Actions** en GitHub y ejecuta el flujo **Build Nexora Downloader APK** (o se ejecutará automáticamente al hacer push).
4. En ~3 minutos podrás descargar **`NexoraDownloader-v1.0.0-release`** y **`NexoraDownloader-v1.0.0-debug`** desde la sección **Artifacts** del workflow.

### Opción B: Compilación local en Termux + Ubuntu ARM64 usando `aapt2` nativo ARM64

Si prefieres compilar localmente en tu teléfono Android (recomendado: mínimo 6 GB de RAM libres y ~4 GB de almacenamiento):

#### 1. En Termux (fuera de Ubuntu)
```bash
pkg update && pkg upgrade -y
pkg install -y proot-distro git curl unzip aapt2
proot-distro install ubuntu
proot-distro login ubuntu
```

#### 2. Dentro de Ubuntu ARM64 (`proot-distro`)
Instala JDK 17, utilidades y un binario nativo ARM64 de `aapt2`:

```bash
apt update && apt upgrade -y
apt install -y openjdk-17-jdk wget unzip curl git aapt google-android-build-tools-installer || true
```

> **Nota sobre `aapt2` ARM64**: En Ubuntu 24.04 ARM64 puedes instalar `apt install -y aapt2` si está disponible en tu repositorio, o copiar el binario nativo `aapt2` de Termux (`/data/data/com.termux/files/usr/bin/aapt2`) a `/usr/local/bin/aapt2`.

#### 3. Instalar Android Command-Line Tools y SDK 35
```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-arm64
export ANDROID_HOME=$HOME/android-sdk
export PATH=$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH

mkdir -p $ANDROID_HOME/cmdline-tools
cd $ANDROID_HOME/cmdline-tools
wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O cmdline-tools.zip
unzip -q cmdline-tools.zip && rm cmdline-tools.zip
mv cmdline-tools latest

yes | sdkmanager --licenses
sdkmanager "platforms;android-35" "build-tools;35.0.0"
```

#### 4. Compilar Nexora Downloader
El script `./build.sh` detecta automáticamente que estás en `aarch64` y pasa `-Pandroid.aapt2FromMavenOverride=<ruta_aapt2_arm64>` a Gradle:

```bash
cd /ruta/a/NexoraDownloader
chmod +x build.sh gradlew
./build.sh release
```

---

## Notas sobre limitaciones de Android

- **Carpeta pública `Downloads` en Android 10+ (Scoped Storage)**: En Android 7–9 se puede escribir directamente en `/storage/emulated/0/Download/NexoraDownloader` tras conceder permiso de almacenamiento. En Android 10–15, si el firmware del televisor restringe escritura directa en carpetas públicas, Nexora cambia automáticamente a su carpeta externa dedicada (`Android/data/com.nexora.downloader/files/Download`), que funciona en todas las versiones sin errores y es totalmente compatible con `FileProvider` para instalar APKs.
- **Permiso de fuentes desconocidas**: Desde Android 8.0 (API 26), Android exige que el usuario active manualmente *"Instalar aplicaciones desconocidas"* para Nexora Downloader antes de lanzar el instalador oficial de APK. Nexora detecta este estado y ofrece un acceso directo a los Ajustes del sistema.
- **Fire TV con Vega OS (modelos nuevos 2025/2026)**: Nexora Downloader es compatible con Android TV, Google TV y dispositivos Fire TV basados en **Fire OS (Android)**. Los dispositivos Fire TV basados en *Vega OS* (Linux no-Android) no ejecutan aplicaciones APK.
