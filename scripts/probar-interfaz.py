#!/usr/bin/env python3
"""Ejecuta Espresso contra el backend real sin incluir contraseñas en código/argumentos."""
from pathlib import Path
import argparse
import json
import os
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]

def run():
    parser = argparse.ArgumentParser()
    parser.add_argument('--credentials', type=Path)
    parser.add_argument('--case', help='Clase o clase#método de instrumentación; por defecto toda la suite')
    parser.add_argument('--api-base-url', help='URL de un backend local de pruebas; no modifica los fuentes')
    args = parser.parse_args()
    project = ROOT
    credential_file = args.credentials or project / 'backend-p3/.env'
    config = {}
    if credential_file.exists():
        config = dict(line.split('=', 1) for line in credential_file.read_text().splitlines()
                      if '=' in line and not line.lstrip().startswith('#'))
    admin = os.environ.get('P3_ADMIN_PASSWORD', config.get('P3_ADMIN_PASSWORD'))
    user = os.environ.get('P3_USER_PASSWORD', config.get('P3_USER_PASSWORD'))
    if not admin or not user:
        raise SystemExit('Configura las credenciales locales del backend real antes de ejecutar la prueba.')
    sdk = Path(os.environ.get('ANDROID_HOME', Path.home() / 'Android/Sdk'))
    adb = str(sdk / 'platform-tools/adb')
    remote = '/data/local/tmp/dssshop-test-login.json'
    capture_script = '/data/local/tmp/dssshop-capturar-test.sh'
    expected = ['T02_catalogo_pixel8_api35', 'T07_carrito_pixel8_api35', 'T10_pedido_confirmado_pixel8_api35',
                'T15_admin_pixel8_api35', 'T12_almacenes_sin_clave_maps_pixel8_api35', 'T09_orientacion_horizontal_pixel8_api35']
    with tempfile.NamedTemporaryFile(mode='w', prefix='dssshop-prueba-', delete=False) as file:
        json.dump({'admin': admin, 'user': user}, file)
        private = Path(file.name)
    try:
        subprocess.run([adb, 'push', str(private), remote], check=True, capture_output=True)
        subprocess.run([adb, 'shell', 'chmod', '600', remote], check=True, capture_output=True)
        subprocess.run([adb, 'push', str(ROOT/'scripts/capturar_test.sh'), capture_script], check=True, capture_output=True)
        for name in expected:
            # Retirar únicamente directorios vacíos producidos por un intento anterior fallido.
            subprocess.run([adb,'shell','rmdir','/data/local/tmp/dssshop-evidencias/'+'Practica3'+'/'+name+'.png'],capture_output=True)
        command = [str(project / 'gradlew'), '--no-daemon', ':app:connectedDebugAndroidTest',
                   '-Pandroid.testInstrumentationRunnerArguments.evidenceVariant=' + 'Practica3']
        if args.case:
            command.append('-Pandroid.testInstrumentationRunnerArguments.class=' + args.case)
        if args.api_base_url:
            command.append('-PapiBaseUrl=' + args.api_base_url)
        try:
            result = subprocess.run(command, cwd=project, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, timeout=300)
        except subprocess.TimeoutExpired as error:
            raise SystemExit('La suite superó 5 minutos; revisar AVD y registros antes de reintentar.') from error
        output = result.stdout.replace(admin, '[REDACTADO]').replace(user, '[REDACTADO]')
        output = output.replace(str(Path.home()), '<HOME>')
        evidence = ROOT / 'artifacts/interfaz'
        evidence.mkdir(parents=True,exist_ok=True)
        (evidence / ('Practica3' + '-interfaz.log')).write_text(output)
        captures = ROOT / 'artifacts/capturas'
        captures.mkdir(parents=True, exist_ok=True)
        for name in expected:
            candidate=captures/(name+'.png')
            if candidate.is_dir() and not any(candidate.iterdir()):
                candidate.rmdir()
        pulled = subprocess.run([adb, 'pull', '/data/local/tmp/dssshop-evidencias/' + 'Practica3' + '/.', str(captures)], capture_output=True)
        invalid = [name for name in expected if not (captures / (name+'.png')).is_file()
                   or (captures / (name+'.png')).read_bytes()[:8] != b'\x89PNG\r\n\x1a\n']
        if not args.case and (pulled.returncode or invalid):
            print('La suite terminó, pero falta verificar capturas: '+str(invalid))
            return 2
        print('\n'.join(output.splitlines()[-45:]))
        return result.returncode
    finally:
        private.unlink(missing_ok=True)
        subprocess.run([adb, 'shell', 'rm', '-f', remote], capture_output=True)
        subprocess.run([adb, 'shell', 'rm', '-f', capture_script], capture_output=True)

if __name__ == '__main__':
    raise SystemExit(run())
