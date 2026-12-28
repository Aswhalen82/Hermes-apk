#!/usr/bin/env bash
set -euo pipefail

PID_FILE="/root/.hermes/gateway.pid"

if [ -f "$PID_FILE" ]; then
  PID="$(cat "$PID_FILE" 2>/dev/null || true)"
  if [ -n "$PID" ] && kill -0 "$PID" 2>/dev/null; then
    echo "Menghentikan Hermes gateway (PID $PID)..."
    kill "$PID" 2>/dev/null || true
    for _ in 1 2 3 4 5; do
      kill -0 "$PID" 2>/dev/null || break
      sleep 1
    done
    if kill -0 "$PID" 2>/dev/null; then
      kill -9 "$PID" 2>/dev/null || true
    fi
  fi
  rm -f "$PID_FILE"
fi

if command -v pkill >/dev/null 2>&1; then
  pkill -f "hermes.*gateway run" 2>/dev/null || true
fi

echo "Gateway dihentikan."
