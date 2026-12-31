#!/usr/bin/env bash
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive
export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export HERMES_HOME=/root/.hermes
export PATH="/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
export SSL_CERT_FILE="/etc/ssl/certs/ca-certificates.crt"
export SSL_CERT_DIR="/etc/ssl/certs"
export CURL_CA_BUNDLE="/etc/ssl/certs/ca-certificates.crt"
export REQUESTS_CA_BUNDLE="/etc/ssl/certs/ca-certificates.crt"
export NODE_EXTRA_CA_CERTS="/etc/ssl/certs/ca-certificates.crt"

mkdir -p "$HERMES_HOME" /root/.local/bin /workspace

ACTION="${1:-probe}"
TARGET="${2:-}"

write_dns_if_needed() {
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
}

load_hermes_env() {
  if [ -f "$HERMES_HOME/.env" ]; then
    set -a
    # shellcheck disable=SC1090
    source "$HERMES_HOME/.env" || true
    set +a
  fi
}

node_major() {
  if ! command -v node >/dev/null 2>&1; then
    echo "0"
    return
  fi
  node -v 2>/dev/null | sed -E 's/^v([0-9]+).*/\1/' || echo "0"
}

ensure_node() {
  write_dns_if_needed
  local maj
  maj="$(node_major)"
  if [ "${maj:-0}" -ge 22 ] && command -v npm >/dev/null 2>&1; then
    echo "OK: Node.js sudah siap ($(node -v), npm $(npm -v))"
    return 0
  fi
  echo "INFO: Memasang Node.js 22 LTS (saat ini: v${maj:-0})..."
  apt-get update -o Acquire::http::Timeout=30 -o Acquire::ForceIPv4=true || apt-get update
  apt-get install -y --no-install-recommends curl ca-certificates gnupg
  local setup_script="/tmp/nodesource_setup_22.sh"
  rm -f "$setup_script"
  curl -4 -fsSL --http1.1 --retry 2 --connect-timeout 20 --max-time 90 \
    "https://deb.nodesource.com/setup_22.x" -o "$setup_script"
  bash "$setup_script"
  rm -f "$setup_script"
  apt-get install -y nodejs
  npm config set audit false >/dev/null 2>&1 || true
  npm config set fund false >/dev/null 2>&1 || true
  npm config set update-notifier false >/dev/null 2>&1 || true
  echo "✓ Node.js $(node -v) & npm $(npm -v) terpasang!"
}

ensure_uv() {
  if command -v uv >/dev/null 2>&1; then
    return 0
  fi
  write_dns_if_needed
  echo "INFO: Memasang uv (Python tool manager)..."
  curl -4 -LsSf --http1.1 "https://astral.sh/uv/install.sh" | sh
  export PATH="/root/.local/bin:$PATH"
}

agent_pkg() {
  case "$1" in
    dsh) echo "@deepseek-ai/dsh" ;;
    opencode) echo "@opencode/cli" ;;
    claude) echo "@anthropic-ai/claude-code" ;;
    codex) echo "@openai/codex" ;;
    gemini) echo "@google/gemini-cli" ;;
    aider) echo "aider-chat" ;;
    *) echo "" ;;
  esac
}

agent_bin() {
  case "$1" in
    dsh) echo "dsh" ;;
    opencode) echo "opencode" ;;
    claude) echo "claude" ;;
    codex) echo "codex" ;;
    gemini) echo "gemini" ;;
    aider) echo "aider" ;;
    *) echo "" ;;
  esac
}

probe_one() {
  local id="$1"
  local bin
  bin="$(agent_bin "$id")"
  if [ -z "$bin" ]; then return; fi
  local found=""
  if command -v "$bin" >/dev/null 2>&1; then
    found="$(command -v "$bin")"
  elif [ -x "/root/.local/bin/$bin" ]; then
    found="/root/.local/bin/$bin"
  fi
  if [ -n "$found" ]; then
    local ver
    ver="$("$found" --version 2>/dev/null | head -n 1 | tr -d '\r' | cut -c1-48 || true)"
    printf "AGENT|%s|1|%s\n" "$id" "${ver:-terpasang}"
  else
    printf "AGENT|%s|0|\n" "$id"
  fi
}

do_probe() {
  if command -v node >/dev/null 2>&1; then
    printf "NODE|%s\n" "$(node -v 2>/dev/null | tr -d '\r' || echo missing)"
  else
    printf "NODE|missing\n"
  fi
  if [ -f "$HERMES_HOME/.synced_provider" ]; then
    while IFS= read -r line; do
      printf "SYNC|%s\n" "$line"
    done < "$HERMES_HOME/.synced_provider"
  fi
  local dsh_pid_file="$HERMES_HOME/dsh-web.pid"
  if [ -f "$dsh_pid_file" ]; then
    local dp
    dp="$(cat "$dsh_pid_file" 2>/dev/null || true)"
    if [ -n "$dp" ] && kill -0 "$dp" 2>/dev/null; then
      printf "WEB|dsh|1\n"
    else
      printf "WEB|dsh|0\n"
    fi
  else
    printf "WEB|dsh|0\n"
  fi
  for id in dsh opencode claude codex gemini aider; do
    probe_one "$id"
  done
}

do_install_or_update() {
  local id="$1"
  local pkg
  pkg="$(agent_pkg "$id")"
  if [ -z "$pkg" ]; then
    echo "ERROR: Agen tidak dikenal: $id" >&2
    exit 1
  fi
  write_dns_if_needed
  if [ -f /root/.hermes-android/scripts/sync-provider.sh ] && [ -n "${HERMES_ANDROID_PROVIDER_SLUG:-}" ]; then
    bash /root/.hermes-android/scripts/sync-provider.sh || true
  fi

  if [ "$id" = "aider" ]; then
    ensure_uv
    echo "INFO: Memasang/memperbarui Aider melalui uv..."
    uv tool install --force --python python3.12 aider-chat
    uv tool update-shell >/dev/null 2>&1 || true
    echo "✓ Aider selesai dipasang!"
  else
    ensure_node
    echo "INFO: Memasang/memperbarui $pkg via npm (global)..."
    echo "INFO: Unduhan pertama dapat memakan waktu 1-4 menit di perangkat mobile."
    if [ "$id" = "opencode" ]; then
      if ! npm install -g --no-audit --no-fund --loglevel=info "${pkg}@latest"; then
        echo "PERINGATAN: npm gagal untuk @opencode/cli, mencoba installer resmi opencode.ai/v2/install..."
        curl -4 -fsSL --http1.1 "https://opencode.ai/v2/install" | bash
      fi
    else
      npm install -g --no-audit --no-fund --loglevel=info "${pkg}@latest"
    fi
    echo "✓ $id ($pkg) selesai dipasang!"
  fi
  probe_one "$id"
}

do_uninstall() {
  local id="$1"
  local pkg
  pkg="$(agent_pkg "$id")"
  if [ -z "$pkg" ]; then
    echo "ERROR: Agen tidak dikenal: $id" >&2
    exit 1
  fi
  if [ "$id" = "aider" ]; then
    if command -v uv >/dev/null 2>&1; then
      uv tool uninstall aider-chat || true
    fi
    rm -f /root/.local/bin/aider || true
  else
    if command -v npm >/dev/null 2>&1; then
      npm uninstall -g "$pkg" || true
    fi
  fi
  echo "✓ $id telah dihapus."
  probe_one "$id"
}

do_start_dsh_web() {
  write_dns_if_needed
  load_hermes_env
  local pid_file="$HERMES_HOME/dsh-web.pid"
  if [ -f "$pid_file" ]; then
    local old
    old="$(cat "$pid_file" 2>/dev/null || true)"
    if [ -n "$old" ] && kill -0 "$old" 2>/dev/null; then
      kill "$old" 2>/dev/null || true
      sleep 1
      kill -9 "$old" 2>/dev/null || true
    fi
    rm -f "$pid_file"
  fi
  if ! command -v dsh >/dev/null 2>&1; then
    echo "ERROR: dsh belum terpasang. Klik Pasang pada kartu DeepSeek Harness terlebih dahulu." >&2
    exit 1
  fi
  echo "Menjalankan DeepSeek Harness Web UI di http://127.0.0.1:3080 ..."
  echo "$$" > "$pid_file"
  cd /workspace
  exec dsh web --no-open
}

do_stop_dsh_web() {
  local pid_file="$HERMES_HOME/dsh-web.pid"
  if [ -f "$pid_file" ]; then
    local old
    old="$(cat "$pid_file" 2>/dev/null || true)"
    if [ -n "$old" ] && kill -0 "$old" 2>/dev/null; then
      kill "$old" 2>/dev/null || true
      sleep 1
      kill -9 "$old" 2>/dev/null || true
    fi
    rm -f "$pid_file"
  fi
  echo "OK: dsh web dihentikan."
}

case "$ACTION" in
  probe) do_probe ;;
  ensure-node) ensure_node ;;
  install|update) do_install_or_update "$TARGET" ;;
  uninstall) do_uninstall "$TARGET" ;;
  start-dsh-web) do_start_dsh_web ;;
  stop-dsh-web) do_stop_dsh_web ;;
  *)
    echo "ERROR: Aksi tidak dikenal: $ACTION" >&2
    exit 1
    ;;
esac
