#!/usr/bin/env bash
# Lanzador local: Spring Boot + Pixel 8/API 35 + DSSShop, sin suites de pruebas.
set -euo pipefail
umask 077

if [[ "${1:-}" == --help || "${1:-}" == -h ]]; then
    cat <<'HELP'
Uso: ./probar-app.sh

Arranca Spring, abre o reutiliza el emulador y compila/instala/abre DSSShop.
Mantén la terminal abierta. Ctrl+C detiene únicamente el Spring que arranque
este script; el emulador permanece abierto. No borra datos ni ejecuta tests.
Si Spring ya estaba disponible, lo reutiliza y termina tras abrir la app.

Opciones mediante variables de entorno:
  P3_JAVA_HOME   Ruta a un JDK 21 (se busca automáticamente si no se indica).
  ANDROID_HOME   SDK Android (por defecto, $HOME/Android/Sdk).
  P3_AVD        AVD a utilizar (por defecto, DSS_Pixel_8_API_35).
  P3_PORT       Puerto de Spring (por defecto, 8080).

La clave de Maps se configura en secrets.properties.
El lanzador no lee ni muestra su contenido; Gradle la utiliza al compilar.
HELP
    exit 0
fi
if (( $# )); then
    printf 'Argumento desconocido. Consulta: %s --help\n' "$0" >&2
    exit 2
fi

fail() { printf 'Error: %s\n' "$*" >&2; exit 1; }
ROOT=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
PROJECT="$ROOT"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
ADB="$SDK/platform-tools/adb"
EMULATOR="$SDK/emulator/emulator"
AVD="${P3_AVD:-DSS_Pixel_8_API_35}"
PORT="${P3_PORT:-8080}"
[[ "$PORT" =~ ^[0-9]{1,5}$ ]] || fail 'P3_PORT debe ser un puerto numérico.'
PORT=$((10#$PORT))
(( PORT > 0 && PORT < 65536 )) || fail 'P3_PORT debe estar entre 1 y 65535.'
export P3_PORT="$PORT"

for tool in curl python3 setsid nohup; do
    command -v "$tool" >/dev/null || fail "Falta la herramienta $tool."
done
[[ -x "$ADB" && -x "$EMULATOR" ]] || fail "No se encuentra el SDK en $SDK; configura ANDROID_HOME."
[[ -x "$PROJECT/gradlew" && -x "$PROJECT/backend-p3/run-local.sh" ]] || fail 'Faltan los scripts del proyecto.'

# Se usa la misma versión que en la verificación de la práctica.
JDK=''
for candidate in "${P3_JAVA_HOME:-}" "${JAVA_HOME:-}" \
    /usr/lib/jvm/java-21-openjdk /usr/lib/jvm/java-21-openjdk-amd64 \
    "$HOME/.local/opt/android-studio/jbr"; do
    if [[ -n "$candidate" && -x "$candidate/bin/java" ]] && \
        "$candidate/bin/java" -version 2>&1 | grep -q 'version "21[.]'; then
        JDK="$candidate"
        break
    fi
done
[[ -n "$JDK" ]] || fail 'No se encuentra JDK 21. Indica P3_JAVA_HOME=/ruta/al/jdk-21.'
export JAVA_HOME="$JDK" P3_JAVA_HOME="$JDK"
export ANDROID_HOME="$SDK" ANDROID_SDK_ROOT="$SDK"
export PATH="$JAVA_HOME/bin:$PATH"

LOGS=$(mktemp -d "${TMPDIR:-/tmp}/dssshop-local.XXXXXX")
backend_pid=''
cleanup() {
    if [[ -n "$backend_pid" ]]; then
        kill -TERM -- "-$backend_pid" 2>/dev/null || true
        wait "$backend_pid" 2>/dev/null || true
    fi
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
printf 'Registros de esta ejecución: %s\n' "$LOGS"

backend_ready() {
    local endpoint
    for endpoint in products stores; do
        curl --noproxy '*' --fail --silent --connect-timeout 1 --max-time 2 \
            "http://127.0.0.1:$PORT/api/$endpoint" | \
            python3 -c 'import json,sys; sys.exit(0 if isinstance(json.load(sys.stdin),list) else 1)' \
            >/dev/null 2>&1 || return 1
    done
}

if backend_ready; then
    printf 'Spring ya está disponible en http://127.0.0.1:%s; se reutiliza.\n' "$PORT"
else
    printf 'Arrancando Spring Boot en el puerto %s...\n' "$PORT"
    setsid "$PROJECT/backend-p3/run-local.sh" >"$LOGS/spring.log" 2>&1 < /dev/null &
    backend_pid=$!
    deadline=$((SECONDS + 180))
    until backend_ready; do
        kill -0 "$backend_pid" 2>/dev/null || fail "Spring terminó. Consulta $LOGS/spring.log (comprueba también si el puerto está ocupado)."
        (( SECONDS < deadline )) || fail "Spring no está listo tras 180 s. Consulta $LOGS/spring.log."
        sleep 2
    done
fi

"$ADB" start-server >/dev/null
find_emulator() {
    local serial state rest name
    while read -r serial state rest; do
        [[ "$serial" == emulator-* ]] || continue
        name=$("$ADB" -s "$serial" emu avd name 2>/dev/null | tr -d '\r' | head -n 1) || continue
        if [[ "$name" == "$AVD" ]]; then
            printf '%s\n' "$serial"
            return 0
        fi
    done < <("$ADB" devices)
    return 1
}

serial=$(find_emulator) || serial=''
if [[ -z "$serial" ]]; then
    "$EMULATOR" -list-avds | grep -Fxq "$AVD" || fail "No existe el AVD $AVD. Créalo en Device Manager o configura P3_AVD."
    printf 'Abriendo emulador %s...\n' "$AVD"
    # Se separa del grupo de la terminal para que siga abierto tras Ctrl+C.
    nohup setsid "$EMULATOR" -avd "$AVD" -no-snapshot-load \
        >"$LOGS/emulator.log" 2>&1 < /dev/null &
else
    printf 'Reutilizando emulador %s (%s).\n' "$AVD" "$serial"
fi

deadline=$((SECONDS + 240))
while :; do
    serial=$(find_emulator) || serial=''
    if [[ -n "$serial" ]] && \
        [[ $("$ADB" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then
        break
    fi
    (( SECONDS < deadline )) || fail "El emulador no está listo tras 240 s. Consulta $LOGS/emulator.log."
    sleep 2
done

printf 'Compilando la app, sin ejecutar tests...\n'
if ! (cd -- "$PROJECT" && ./gradlew --console=plain \
    "-PapiBaseUrl=http://10.0.2.2:$PORT/" :app:assembleDebug) >"$LOGS/android-build.log" 2>&1; then
    fail "La compilación falló. Consulta $LOGS/android-build.log."
fi
printf 'Instalando y abriendo DSSShop...\n'
"$ADB" -s "$serial" install -r "$PROJECT/app/build/outputs/apk/debug/app-debug.apk"
"$ADB" -s "$serial" shell am start -n es.ugr.dss.dssshop/.MainActivity >/dev/null
printf 'App abierta. Backend desde Android: http://10.0.2.2:%s/\n' "$PORT"
printf 'Accesos de demostración: user / user (USER), admin / admin (ADMIN).\n'
if [[ -n "$backend_pid" ]]; then
    printf 'Mantén esta terminal abierta. Ctrl+C detiene Spring; el emulador permanece abierto.\n'
    wait "$backend_pid"
else
    printf 'Spring ya estaba en ejecución y seguirá activo al terminar este lanzador.\n'
fi
