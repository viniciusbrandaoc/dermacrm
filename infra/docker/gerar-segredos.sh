#!/usr/bin/env bash
# Gera infra/docker/.env.prod com segredos aleatórios (nunca versionado: .env.* está no .gitignore).
# Uso: infra/docker/gerar-segredos.sh [dominio-ou-vazio] [url-publica]
#   sem argumentos: HTTP simples em http://localhost
#   com domínio:    infra/docker/gerar-segredos.sh dermacrm.exemplo.com.br
set -euo pipefail

pasta="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
saida="$pasta/.env.prod"
dominio="${1:-}"

if [ -e "$saida" ]; then
  echo "Já existe $saida. Apague-o se quiser gerar de novo (os dados do banco ficam presos à senha antiga)." >&2
  exit 1
fi
command -v openssl >/dev/null || { echo "openssl é necessário." >&2; exit 1; }

if [ -n "$dominio" ]; then
  url="https://$dominio"
  cookie_seguro=true
else
  url="${2:-http://localhost}"
  cookie_seguro=false
fi

aleatorio() { openssl rand -hex 24; }
base64_32() { openssl rand -base64 32 | tr -d '\n'; }

demo_senha="$(openssl rand -base64 96 | tr -dc 'A-HJ-NP-Za-km-z2-9' | head -c 16)"

chave_privada="$(openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 2>/dev/null)"
privada_b64="$(printf '%s\n' "$chave_privada" | grep -v -e '-----' | tr -d '\n')"
publica_b64="$(printf '%s\n' "$chave_privada" | openssl pkey -pubout | grep -v -e '-----' | tr -d '\n')"

umask 077
cat > "$saida" <<EOF
DOMINIO=$dominio
URL_FRONTEND=$url
S3_ENDPOINT_PUBLICO=$url
COOKIE_SEGURO=$cookie_seguro
DEMO_SENHA=$demo_senha
VIACEP=real
DB_USER=dermacrm
DB_PASSWORD=$(aleatorio)
REDIS_PASSWORD=$(aleatorio)
RABBITMQ_USER=dermacrm
RABBITMQ_PASSWORD=$(aleatorio)
S3_ACCESS_KEY=$(openssl rand -hex 10)
S3_SECRET_KEY=$(aleatorio)
S3_BUCKET=dermacrm-arquivos
JWT_CHAVE_PRIVADA=$privada_b64
JWT_CHAVE_PUBLICA=$publica_b64
CHAVE_CIFRA=$(base64_32)
CHAVE_HASH=$(base64_32)
EOF

echo "Criado $saida (permissão 600). Não o versione nem o compartilhe."
echo
echo "Senha dos usuários da demo (mostrada só agora; também está no .env.prod): $demo_senha"
echo "Entregue ao professor por fora do repositório (mensagem privada). Não a cole em PR, README ou issue."
