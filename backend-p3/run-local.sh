#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
if [[ -z "${P3_ADMIN_PASSWORD:-}" || -z "${P3_USER_PASSWORD:-}" ]]; then
    if [[ ! -f .env ]]; then
        python3 - <<'PY'
from pathlib import Path
import secrets
p = Path('.env')
p.touch(mode=0o600, exist_ok=False)
p.write_text('P3_ADMIN_PASSWORD=admin' + '\nP3_USER_PASSWORD=' + secrets.token_hex(16) + '\n')
PY
        printf '%s\n' 'Credenciales locales generadas en backend-p3/.env (no se incluyen en Git ni ZIP).'
    fi
    set -a
    . ./.env
    set +a
fi
if [[ -n "${P3_JAVA_HOME:-}" ]]; then export JAVA_HOME="$P3_JAVA_HOME"; export PATH="$JAVA_HOME/bin:$PATH"; fi
exec ./mvnw -B -ntp spring-boot:run "$@"
