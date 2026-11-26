#!/usr/bin/env bash
# Formata só o arquivo que o agente acabou de editar (PostToolUse em Edit, Write e MultiEdit).
#   .java          -> Spotless (formatador Eclipse) só naquele arquivo, Maven offline.
#   .ts/.tsx/...   -> Prettier e ESLint --fix só naquele arquivo.
# Limite de 9 s por ferramenta: se passar disso, a checagem vira etapa de CI, não hook.
# Erro de ESLint que não tem correção automática volta para o Claude (exit 2).
set -uo pipefail

entrada=$(cat)
arquivo=$(printf '%s' "$entrada" | python3 -c 'import json,sys; print((json.load(sys.stdin).get("tool_input") or {}).get("file_path",""))' 2>/dev/null)
[ -z "$arquivo" ] && exit 0
[ -f "$arquivo" ] || exit 0

raiz="${CLAUDE_PROJECT_DIR:-$(pwd)}"
case "$arquivo" in
  "$raiz"/backend/*.java)
    cd "$raiz/backend" || exit 0
    alvo=$(python3 -c 'import re,sys; print(re.escape(sys.argv[1]))' "$arquivo")
    saida=$(MAVEN_OPTS="-XX:TieredStopAtLevel=1 -XX:+UseSerialGC" timeout 9 ./mvnw -q -B -o spotless:apply -DspotlessFiles="$alvo" 2>&1)
    codigo=$?
    # 124 = estourou o limite: não trava o agente; o spotless:check do CI pega.
    if [ $codigo -ne 0 ] && [ $codigo -ne 124 ]; then
      echo "Spotless falhou em $arquivo:" >&2
      printf '%s\n' "$saida" | grep -E 'ERROR' | head -5 >&2
      exit 2
    fi
    ;;
  "$raiz"/frontend/src/api/gerado/*)
    exit 0
    ;;
  "$raiz"/frontend/*.ts | "$raiz"/frontend/*.tsx | "$raiz"/frontend/*.js | "$raiz"/frontend/*.css | "$raiz"/frontend/*.json)
    cd "$raiz/frontend" || exit 0
    timeout 9 node_modules/.bin/prettier --write --log-level warn "$arquivo" >/dev/null 2>&1
    case "$arquivo" in
      *.ts | *.tsx)
        saida=$(timeout 9 node_modules/.bin/eslint --fix --max-warnings=0 "$arquivo" 2>&1)
        codigo=$?
        if [ $codigo -ne 0 ] && [ $codigo -ne 124 ]; then
          echo "ESLint encontrou problemas em $arquivo:" >&2
          printf '%s\n' "$saida" | grep -E 'error|warning' | head -8 >&2
          exit 2
        fi
        ;;
    esac
    ;;
esac
exit 0
