#!/usr/bin/env bash
set -euo pipefail

export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export HERMES_HOME=/root/.hermes
export PATH="/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
export UV_NO_CONFIG=1

INSTALL_DIR="/opt/hermes-agent"

if [ ! -d "$INSTALL_DIR/.git" ]; then
  echo "ERROR: $INSTALL_DIR belum terpasang." >&2
  exit 1
fi

echo "[1/2] Memperbarui source NousResearch/hermes-agent..."
git -C "$INSTALL_DIR" fetch --depth 1 origin main
git -C "$INSTALL_DIR" pull --ff-only origin main

echo "[2/2] Menyinkronkan runtime & dependensi..."
if [ -x /root/.local/bin/hermes ]; then
  /root/.local/bin/hermes update || bash "$INSTALL_DIR/scripts/install.sh" \
    --non-interactive --skip-browser --skip-computer-use --no-gateway-service \
    --dir "$INSTALL_DIR" --hermes-home "$HERMES_HOME"
else
  bash "$INSTALL_DIR/scripts/install.sh" \
    --non-interactive --skip-browser --skip-computer-use --no-gateway-service \
    --dir "$INSTALL_DIR" --hermes-home "$HERMES_HOME"
fi

echo "Pembaruan Hermes Agent selesai."
