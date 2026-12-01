#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
if [[ -z "${P3_ADMIN_PASSWORD:-}" || -z "${P3_USER_PASSWORD:-}" ]]; then
    admin_override="${P3_ADMIN_PASSWORD:-}"
    user_override="${P3_USER_PASSWORD:-}"
    python3 - <<'PY'
from pathlib import Path
import os
p = Path('.env')
if not p.exists():
    p.touch(mode=0o600, exist_ok=False)
    p.write_text('P3_ADMIN_PASSWORD=admin\nP3_USER_PASSWORD=user\n')
elif not os.environ.get('P3_USER_PASSWORD'):
    # Migrar la contraseña aleatoria anterior al acceso de demo solicitado.
    lines = [line for line in p.read_text().splitlines() if not line.startswith('P3_USER_PASSWORD=')]
    p.write_text('\n'.join(lines + ['P3_USER_PASSWORD=user']) + '\n')
p.chmod(0o600)
PY
    printf '%s\n' 'Configuración local preparada en backend-p3/.env (no se incluye en Git ni ZIP).'
    set -a
    . ./.env
    set +a
    export P3_ADMIN_PASSWORD="${admin_override:-$P3_ADMIN_PASSWORD}"
    export P3_USER_PASSWORD="${user_override:-$P3_USER_PASSWORD}"
fi
if [[ -n "${P3_JAVA_HOME:-}" ]]; then export JAVA_HOME="$P3_JAVA_HOME"; export PATH="$JAVA_HOME/bin:$PATH"; fi
exec ./mvnw -B -ntp spring-boot:run "$@"
