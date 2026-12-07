#!/bin/sh
#
# Nexora Downloader - Gradle Wrapper (Gradle 8.10.2)
# Automatically bootstraps gradle-wrapper.jar on first run if absent.
#

set -e

APP_HOME=$(cd "$(dirname "$0")" && pwd)
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
GRADLE_VERSION="8.10.2"

if [ ! -f "$WRAPPER_JAR" ]; then
    echo "gradle-wrapper.jar no encontrado localmente. Descargando wrapper oficial de Gradle $GRADLE_VERSION..."
    mkdir -p "$(dirname "$WRAPPER_JAR")"
    if command -v curl >/dev/null 2>&1; then
        curl -fsSL "https://raw.githubusercontent.com/gradle/gradle/v${GRADLE_VERSION}/gradle/wrapper/gradle-wrapper.jar" -o "$WRAPPER_JAR" \
            || {
                echo "No se pudo descargar gradle-wrapper.jar directamente. Intentando con gradle del sistema..."
                if command -v gradle >/dev/null 2>&1; then
                    gradle wrapper --gradle-version "$GRADLE_VERSION"
                else
                    echo "Error: Instala 'curl' o 'gradle' para inicializar el wrapper." >&2
                    exit 1
                fi
            }
    elif command -v gradle >/dev/null 2>&1; then
        gradle wrapper --gradle-version "$GRADLE_VERSION"
    else
        echo "Error: Se requiere 'curl' o 'gradle' para obtener gradle-wrapper.jar." >&2
        exit 1
    fi
fi

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
    JAVACMD="java"
else
    echo "Error: JAVA_HOME no está configurado y 'java' no se encontró en el PATH." >&2
    exit 1
fi

exec "$JAVACMD" \
    -Xmx64m -Xms64m \
    "-Dorg.gradle.appname=gradlew" \
    -classpath "$WRAPPER_JAR" \
    org.gradle.wrapper.GradleWrapperMain \
    "$@"
