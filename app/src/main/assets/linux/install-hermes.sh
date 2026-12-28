#!/usr/bin/env bash
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive
export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export HERMES_HOME=/root/.hermes
export PATH="/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
export UV_NO_CONFIG=1

INSTALL_DIR="/opt/hermes-agent"
REPO_URL="https://github.com/NousResearch/hermes-agent.git"

mkdir -p "$HERMES_HOME" /root/.local/bin /opt /workspace

if [ ! -f /etc/resolv.conf ] || ! grep -q "nameserver" /etc/resolv.conf 2>/dev/null; then
  printf "nameserver 8.8.8.8\nnameserver 1.1.1.1\n" > /etc/resolv.conf
fi

echo "[1/4] Mengambil source resmi NousResearch/hermes-agent..."
if [ -d "$INSTALL_DIR/.git" ]; then
  git -C "$INSTALL_DIR" fetch --depth 1 origin main || true
  git -C "$INSTALL_DIR" pull --ff-only origin main || true
else
  rm -rf "$INSTALL_DIR"
  git clone --depth 1 "$REPO_URL" "$INSTALL_DIR"
fi

echo "[2/4] Menjalankan installer resmi Hermes Agent (tanpa browser/desktop)..."
if [ -f "$INSTALL_DIR/scripts/install.sh" ]; then
  bash "$INSTALL_DIR/scripts/install.sh" \
    --non-interactive \
    --skip-browser \
    --skip-computer-use \
    --no-gateway-service \
    --verbose \
    --dir "$INSTALL_DIR" \
    --hermes-home "$HERMES_HOME"
elif [ -f "$INSTALL_DIR/setup-hermes.sh" ]; then
  bash "$INSTALL_DIR/setup-hermes.sh" --runtime-only
else
  echo "ERROR: script installer resmi tidak ditemukan di $INSTALL_DIR" >&2
  exit 1
fi

echo "[3/4] Menulis konfigurasi API server lokal (127.0.0.1:8642)..."
ENV_FILE="$HERMES_HOME/.env"
touch "$ENV_FILE"
chmod 600 "$ENV_FILE" || true

set_env_kv() {
  local key="$1"
  local value="$2"
  local tmp_file
  tmp_file="$(mktemp)"
  grep -v "^${key}=" "$ENV_FILE" > "$tmp_file" || true
  printf "%s=%s\n" "$key" "$value" >> "$tmp_file"
  mv "$tmp_file" "$ENV_FILE"
}

if [ -n "${HERMES_ANDROID_API_KEY:-}" ]; then
  set_env_kv "API_SERVER_KEY" "$HERMES_ANDROID_API_KEY"
fi
set_env_kv "API_SERVER_HOST" "127.0.0.1"
set_env_kv "API_SERVER_PORT" "8642"
set_env_kv "API_SERVER_MODEL_NAME" "hermes-agent"

if [ -n "${HERMES_ANDROID_PROVIDER_KEY:-}" ] && [ -n "${HERMES_ANDROID_PROVIDER_ENV:-}" ]; then
  set_env_kv "$HERMES_ANDROID_PROVIDER_ENV" "$HERMES_ANDROID_PROVIDER_KEY"
fi

echo "[4/4] Memverifikasi CLI hermes..."
HERMES_BIN="$(command -v hermes || true)"
if [ -z "$HERMES_BIN" ] && [ -x /root/.local/bin/hermes ]; then
  HERMES_BIN="/root/.local/bin/hermes"
elif [ -z "$HERMES_BIN" ] && [ -x "$INSTALL_DIR/.venv/bin/hermes" ]; then
  HERMES_BIN="$INSTALL_DIR/.venv/bin/hermes"
fi

if [ -n "$HERMES_BIN" ]; then
  echo "CLI ditemukan: $HERMES_BIN"
  "$HERMES_BIN" --version || true
else
  echo "PERINGATAN: binary hermes belum ditemukan di PATH, cek log instalasi di atas." >&2
fi

touch "$HERMES_HOME/.hermes_ready"
echo "Instalasi Hermes Agent selesai!"
