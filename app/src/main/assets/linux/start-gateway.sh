#!/usr/bin/env bash
set -euo pipefail

export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export HERMES_HOME=/root/.hermes
export PATH="/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
export GIT_SSL_CAINFO=/etc/ssl/certs/ca-certificates.crt
export SSL_CERT_FILE=/etc/ssl/certs/ca-certificates.crt
export SSL_CERT_DIR=/etc/ssl/certs
export CURL_CA_BUNDLE=/etc/ssl/certs/ca-certificates.crt
export REQUESTS_CA_BUNDLE=/etc/ssl/certs/ca-certificates.crt

INSTALL_DIR="/opt/hermes-agent"
ENV_FILE="$HERMES_HOME/.env"
PID_FILE="$HERMES_HOME/gateway.pid"

mkdir -p "$HERMES_HOME"

if [ -n "${HERMES_ANDROID_DNS_SERVERS:-}" ] || [ ! -s /etc/resolv.conf ]; then
  rm -f /etc/resolv.conf
  {
    for ns in ${HERMES_ANDROID_DNS_SERVERS:-}; do
      printf "nameserver %s\n" "$ns"
    done
    printf "nameserver 8.8.8.8\nnameserver 1.1.1.1\nnameserver 9.9.9.9\n"
    printf "options timeout:2 attempts:2 single-request\n"
  } | awk '!seen[$0]++' > /etc/resolv.conf
  chmod 644 /etc/resolv.conf || true
fi

if [ -f /root/.hermes-android/scripts/sync-provider.sh ] && { [ -n "${HERMES_ANDROID_PROVIDER_SLUG:-}" ] || [ -n "${HERMES_ANDROID_PROVIDER_KEY:-}" ] || [ -n "${HERMES_ANDROID_API_KEY:-}" ]; }; then
  bash /root/.hermes-android/scripts/sync-provider.sh || true
fi

if [ -f "$ENV_FILE" ]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE" || true
  set +a
fi

if [ -n "${HERMES_ANDROID_API_KEY:-}" ]; then
  export API_SERVER_KEY="$HERMES_ANDROID_API_KEY"
fi
export API_SERVER_HOST="${API_SERVER_HOST:-127.0.0.1}"
export API_SERVER_PORT="${API_SERVER_PORT:-8642}"
export API_SERVER_MODEL_NAME="${API_SERVER_MODEL_NAME:-hermes-agent}"

if [ -z "${API_SERVER_KEY:-}" ] || [ "${#API_SERVER_KEY}" -lt 16 ]; then
  echo "ERROR: API_SERVER_KEY tidak tersedia atau kurang dari 16 karakter." >&2
  exit 1
fi

HERMES_BIN="$(command -v hermes || true)"
if [ -z "$HERMES_BIN" ] && [ -x /root/.local/bin/hermes ]; then
  HERMES_BIN="/root/.local/bin/hermes"
elif [ -z "$HERMES_BIN" ] && [ -x "$INSTALL_DIR/.venv/bin/hermes" ]; then
  HERMES_BIN="$INSTALL_DIR/.venv/bin/hermes"
fi

if [ -z "$HERMES_BIN" ]; then
  echo "ERROR: hermes CLI belum terpasang. Jalankan langkah 3 terlebih dahulu." >&2
  exit 1
fi

if [ -f "$PID_FILE" ]; then
  OLD_PID="$(cat "$PID_FILE" 2>/dev/null || true)"
  if [ -n "$OLD_PID" ] && kill -0 "$OLD_PID" 2>/dev/null; then
    echo "Menghentikan proses gateway lama (PID $OLD_PID)..."
    kill "$OLD_PID" 2>/dev/null || true
    sleep 1
    kill -9 "$OLD_PID" 2>/dev/null || true
  fi
  rm -f "$PID_FILE"
fi

echo "$$" > "$PID_FILE"
echo "Menjalankan $HERMES_BIN gateway run di http://${API_SERVER_HOST}:${API_SERVER_PORT} ..."
exec "$HERMES_BIN" gateway run
