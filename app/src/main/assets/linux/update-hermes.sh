#!/usr/bin/env bash
set -euo pipefail

export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export HERMES_HOME=/root/.hermes
export PATH="/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
export UV_NO_CONFIG=1
export GIT_TERMINAL_PROMPT=0
export GIT_SSL_CAINFO=/etc/ssl/certs/ca-certificates.crt
export SSL_CERT_FILE=/etc/ssl/certs/ca-certificates.crt
export SSL_CERT_DIR=/etc/ssl/certs
export CURL_CA_BUNDLE=/etc/ssl/certs/ca-certificates.crt
export REQUESTS_CA_BUNDLE=/etc/ssl/certs/ca-certificates.crt

INSTALL_DIR="/opt/hermes-agent"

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

if [ ! -d "$INSTALL_DIR/.git" ]; then
  echo "INFO: Instalasi bukan git checkout (fallback tarball), menjalankan ulang install-hermes.sh..."
  exec bash /root/.hermes-android/scripts/install-hermes.sh
fi

echo "[1/2] Memperbarui source NousResearch/hermes-agent..."
git -c http.version=HTTP/1.1 -C "$INSTALL_DIR" fetch --depth 1 origin main
git -c http.version=HTTP/1.1 -C "$INSTALL_DIR" pull --ff-only origin main

echo "[2/2] Menyinkronkan runtime & dependensi..."
if [ -x /root/.local/bin/hermes ]; then
  /root/.local/bin/hermes update || bash "$INSTALL_DIR/scripts/install.sh" \
    --channel main --non-interactive --skip-browser --skip-computer-use --no-gateway-service \
    --dir "$INSTALL_DIR" --hermes-home "$HERMES_HOME"
else
  bash "$INSTALL_DIR/scripts/install.sh" \
    --channel main --non-interactive --skip-browser --skip-computer-use --no-gateway-service \
    --dir "$INSTALL_DIR" --hermes-home "$HERMES_HOME"
fi

echo "Pembaruan Hermes Agent selesai."
