#!/system/bin/sh
set -eu
# UiAutomation no interpreta redirecciones; este script se ejecuta explícitamente con sh.
source_file="$1"
destination_file="$2"
case "$source_file" in
    /data/user/0/es.ugr.dss.dssshop/files/evidencias/*.png) ;;
    *) exit 2 ;;
esac
case "$destination_file" in
    /data/local/tmp/dssshop-evidencias/Practica3/*.png) ;;
    *) exit 2 ;;
esac
mkdir -p "${destination_file%/*}"
run-as es.ugr.dss.dssshop cat "$source_file" > "$destination_file"
printf 'CAPTURE_OK\n'
