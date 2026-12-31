#!/usr/bin/env bash
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive
export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export HERMES_HOME=/root/.hermes
export PATH="/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
export UV_NO_CONFIG=1
export GIT_TERMINAL_PROMPT=0
export GIT_HTTP_LOW_SPEED_LIMIT=1000
export GIT_HTTP_LOW_SPEED_TIME=30

INSTALL_DIR="/opt/hermes-agent"
REPO_URL="https://github.com/NousResearch/hermes-agent.git"
TARBALL_URL="https://codeload.github.com/NousResearch/hermes-agent/tar.gz/refs/heads/main"
HOST_TARBALL="/workspace/.hermes-agent-src.tar.gz"
CA_BUNDLE="/etc/ssl/certs/ca-certificates.crt"

mkdir -p "$HERMES_HOME" /root/.local/bin /opt /workspace

write_resolv_conf() {
  rm -f /etc/resolv.conf
  local servers="${HERMES_ANDROID_DNS_SERVERS:-}"
  {
    if [ -n "$servers" ]; then
      for ns in $servers; do
        printf "nameserver %s\n" "$ns"
      done
    fi
    printf "nameserver 8.8.8.8\n"
    printf "nameserver 1.1.1.1\n"
    printf "nameserver 9.9.9.9\n"
    printf "options timeout:2 attempts:2 single-request\n"
  } | awk '!seen[$0]++' > /etc/resolv.conf
  chmod 644 /etc/resolv.conf || true
}

ensure_hosts() {
  if ! grep -q "127.0.0.1" /etc/hosts 2>/dev/null; then
    rm -f /etc/hosts
    cat > /etc/hosts <<'EOF'
127.0.0.1 localhost
::1       localhost ip6-localhost ip6-loopback
EOF
    chmod 644 /etc/hosts || true
  fi
}

write_resolv_conf
ensure_hosts

# Ensure git, curl, and CA bundle are actually usable before cloning
if ! command -v git >/dev/null 2>&1 || ! command -v curl >/dev/null 2>&1; then
  echo "INFO: git atau curl belum tersedia, menjalankan bootstrap-env.sh..."
  if [ -f /root/.hermes-android/scripts/bootstrap-env.sh ]; then
    bash /root/.hermes-android/scripts/bootstrap-env.sh
  else
    echo "ERROR: bootstrap-env.sh tidak ditemukan." >&2
    exit 1
  fi
fi

if [ ! -s "$CA_BUNDLE" ]; then
  echo "INFO: Bundle CA belum ada, mencoba membangun ulang ca-certificates..."
  update-ca-certificates --fresh || true
  if [ ! -s "$CA_BUNDLE" ]; then
    apt-get update -o Acquire::http::Timeout=30 -o Acquire::ForceIPv4=true || apt-get update || true
    apt-get install -y --reinstall ca-certificates openssl || true
    update-ca-certificates --fresh || true
  fi
fi

export GIT_SSL_CAINFO="$CA_BUNDLE"
export SSL_CERT_FILE="$CA_BUNDLE"
export SSL_CERT_DIR="/etc/ssl/certs"
export CURL_CA_BUNDLE="$CA_BUNDLE"
export REQUESTS_CA_BUNDLE="$CA_BUNDLE"

echo "INFO: Diagnostik jaringan (id=$(id -u)/$(id -G 2>/dev/null || echo ?), CA=$([ -s "$CA_BUNDLE" ] && echo OK || echo MISSING))"
if command -v getent >/dev/null 2>&1; then
  if getent hosts github.com >/dev/null 2>&1; then
    echo "INFO: DNS github.com OK ($(getent hosts github.com | head -n 1 | awk '{print $1}'))"
  else
    echo "PERINGATAN: DNS github.com gagal melalui resolver Ubuntu (/etc/resolv.conf):"
    cat /etc/resolv.conf || true
  fi
fi

USED_TARBALL=false
extract_tarball() {
  local archive="$1"
  local tmp_dir
  tmp_dir="$(mktemp -d /opt/.hermes-extract-XXXXXX)"
  echo "INFO: Mengekstrak source archive ke $INSTALL_DIR..."
  tar -xzf "$archive" -C "$tmp_dir"
  local inner
  inner="$(find "$tmp_dir" -mindepth 1 -maxdepth 1 -type d | head -n 1)"
  if [ -z "$inner" ]; then
    rm -rf "$tmp_dir"
    echo "ERROR: Isi tarball Hermes kosong atau tidak valid." >&2
    return 1
  fi
  rm -rf "$INSTALL_DIR"
  mv "$inner" "$INSTALL_DIR"
  rm -rf "$tmp_dir"
  USED_TARBALL=true
  return 0
}

echo "[1/4] Mengambil source resmi NousResearch/hermes-agent..."
if [ -d "$INSTALL_DIR/.git" ]; then
  git -c http.version=HTTP/1.1 -C "$INSTALL_DIR" fetch --depth 1 origin main || true
  git -c http.version=HTTP/1.1 -C "$INSTALL_DIR" pull --ff-only origin main || true
elif [ -s "$HOST_TARBALL" ]; then
  echo "INFO: Menggunakan tarball yang sudah diunduh lewat jaringan Android native..."
  extract_tarball "$HOST_TARBALL"
  rm -f "$HOST_TARBALL" || true
else
  rm -rf "$INSTALL_DIR"
  if git -c http.version=HTTP/1.1 clone --depth 1 --single-branch --branch main "$REPO_URL" "$INSTALL_DIR"; then
    echo "INFO: Clone git berhasil."
  else
    echo "PERINGATAN: git clone percobaan 1 gagal, memeriksa koneksi HTTPS ke github.com..."
    curl -4 -sS -I --http1.1 --connect-timeout 10 --max-time 15 --cacert "$CA_BUNDLE" "https://github.com/NousResearch/hermes-agent" 2>&1 | head -n 12 || true
    rm -rf "$INSTALL_DIR"
    if git -c http.version=HTTP/1.1 -c http.postBuffer=524288000 clone --depth 1 --single-branch --branch main "$REPO_URL" "$INSTALL_DIR"; then
      echo "INFO: Clone git percobaan 2 berhasil."
    else
      echo "PERINGATAN: git clone gagal, mencoba unduh tarball via curl (IPv4 + HTTP/1.1)..."
      rm -rf "$INSTALL_DIR"
      TMP_TAR="/tmp/hermes-agent-src.tar.gz"
      rm -f "$TMP_TAR"
      if curl -4 -fSL --http1.1 --retry 2 --connect-timeout 15 --max-time 180 --cacert "$CA_BUNDLE" "$TARBALL_URL" -o "$TMP_TAR"; then
        extract_tarball "$TMP_TAR"
        rm -f "$TMP_TAR"
      else
        rm -f "$TMP_TAR"
        echo "ERROR: Gagal mengakses GitHub dari dalam Linux (baik git maupun curl). Meminta fallback unduh lewat Android native..." >&2
        exit 42
      fi
    fi
  fi
fi

echo "[2/4] Menjalankan installer resmi Hermes Agent (tanpa browser/desktop)..."
if [ "$USED_TARBALL" = false ] && [ -d "$INSTALL_DIR/.git" ] && [ -f "$INSTALL_DIR/scripts/install.sh" ]; then
  bash "$INSTALL_DIR/scripts/install.sh" \
    --channel main \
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

# Ensure `hermes` CLI shim exists if setup-hermes.sh installed only into venv
if [ ! -x /root/.local/bin/hermes ]; then
  for candidate in "$INSTALL_DIR/.venv/bin/hermes" "$HERMES_HOME/venv/bin/hermes"; do
    if [ -x "$candidate" ]; then
      ln -sf "$candidate" /root/.local/bin/hermes
      break
    fi
  done
fi

echo "[3/4] Menulis konfigurasi API server & provider ke .env dan config.yaml..."
if [ -f /root/.hermes-android/scripts/sync-provider.sh ]; then
  bash /root/.hermes-android/scripts/sync-provider.sh
else
  ENV_FILE="$HERMES_HOME/.env"
  touch "$ENV_FILE"
  chmod 600 "$ENV_FILE" || true
  set_env_kv() {
    local key="$1"
    local value="$2"
    local tmp_file
    tmp_file="$(mktemp)"
    awk -v k="$key" 'index($0, k "=") != 1' "$ENV_FILE" > "$tmp_file" || true
    printf "%s=%s\n" "$key" "$value" >> "$tmp_file"
    mv "$tmp_file" "$ENV_FILE"
  }
  [ -n "${HERMES_ANDROID_API_KEY:-}" ] && set_env_kv "API_SERVER_KEY" "$HERMES_ANDROID_API_KEY"
  set_env_kv "API_SERVER_HOST" "127.0.0.1"
  set_env_kv "API_SERVER_PORT" "8642"
  set_env_kv "API_SERVER_MODEL_NAME" "hermes-agent"
  set_env_kv "SSL_CERT_FILE" "$CA_BUNDLE"
  set_env_kv "CURL_CA_BUNDLE" "$CA_BUNDLE"
  set_env_kv "REQUESTS_CA_BUNDLE" "$CA_BUNDLE"
  set_env_kv "GIT_SSL_CAINFO" "$CA_BUNDLE"
  if [ -n "${HERMES_ANDROID_PROVIDER_KEY:-}" ] && [ -n "${HERMES_ANDROID_PROVIDER_ENV:-}" ]; then
    set_env_kv "$HERMES_ANDROID_PROVIDER_ENV" "$HERMES_ANDROID_PROVIDER_KEY"
  fi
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
