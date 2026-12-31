#!/usr/bin/env bash
set -euo pipefail

export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export HERMES_HOME=/root/.hermes

mkdir -p "$HERMES_HOME"
ENV_FILE="$HERMES_HOME/.env"
CONFIG_FILE="$HERMES_HOME/config.yaml"
CA_BUNDLE="/etc/ssl/certs/ca-certificates.crt"

touch "$ENV_FILE"
chmod 600 "$ENV_FILE" || true

# Safe dotenv + YAML updater: prefers python3 (zero external deps), falls back to POSIX awk/sed.
if command -v python3 >/dev/null 2>&1; then
  python3 - "$ENV_FILE" "$CONFIG_FILE" "$CA_BUNDLE" <<'PYEOF'
import json
import os
import re
import sys
import tempfile

env_path, cfg_path, ca_bundle = sys.argv[1], sys.argv[2], sys.argv[3]

def clean(val: str) -> str:
    return (val or "").replace("\r", "").replace("\n", "").strip()

def format_dotenv_val(val: str) -> str:
    if val == "":
        return ""
    if re.fullmatch(r"[A-Za-z0-9_./:@+-]+", val):
        return val
    # Single-quote safely for bash `source` and python-dotenv parsers
    escaped = val.replace("'", "'\"'\"'")
    return f"'{escaped}'"

def load_env_lines(path: str):
    if not os.path.exists(path):
        return []
    with open(path, "r", encoding="utf-8", errors="replace") as f:
        return f.read().splitlines()

def upsert_env(updates: dict, removals=()):
    lines = load_env_lines(env_path)
    out = []
    seen = set()
    remove_set = set(removals)
    for line in lines:
        m = re.match(r"^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=", line)
        if m:
            k = m.group(1)
            if k in remove_set and k not in updates:
                continue
            if k in updates:
                if k not in seen:
                    out.append(f"{k}={format_dotenv_val(updates[k])}")
                    seen.add(k)
                continue
        out.append(line)
    for k, v in updates.items():
        if k not in seen:
            out.append(f"{k}={format_dotenv_val(v)}")
    fd, tmp_name = tempfile.mkstemp(dir=os.path.dirname(env_path), prefix=".env.tmp.")
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as f:
            f.write("\n".join(out) + "\n")
        os.chmod(tmp_name, 0o600)
        os.replace(tmp_name, env_path)
    finally:
        if os.path.exists(tmp_name):
            os.unlink(tmp_name)

updates = {
    "API_SERVER_HOST": "127.0.0.1",
    "API_SERVER_PORT": "8642",
    "API_SERVER_MODEL_NAME": "hermes-agent",
    "SSL_CERT_FILE": ca_bundle,
    "CURL_CA_BUNDLE": ca_bundle,
    "REQUESTS_CA_BUNDLE": ca_bundle,
    "GIT_SSL_CAINFO": ca_bundle,
}

api_server_key = clean(os.environ.get("HERMES_ANDROID_API_KEY", ""))
if len(api_server_key) >= 16:
    updates["API_SERVER_KEY"] = api_server_key

slug = clean(os.environ.get("HERMES_ANDROID_PROVIDER_SLUG", ""))
model = clean(os.environ.get("HERMES_ANDROID_PROVIDER_MODEL", ""))
base_url = clean(os.environ.get("HERMES_ANDROID_PROVIDER_BASE_URL", ""))
provider_env = clean(os.environ.get("HERMES_ANDROID_PROVIDER_ENV", ""))
provider_key = clean(os.environ.get("HERMES_ANDROID_PROVIDER_KEY", ""))
dialect = clean(os.environ.get("HERMES_ANDROID_PROVIDER_DIALECT", "openai")).lower()

removals = []
if slug:
    if dialect == "anthropic":
        removals.extend(["OPENAI_BASE_URL", "OPENAI_API_BASE"])
    else:
        removals.extend(["ANTHROPIC_BASE_URL"])

if provider_env and provider_key:
    updates[provider_env] = provider_key
    if slug == "gemini":
        updates["GOOGLE_API_KEY"] = provider_key
    if slug == "custom" and dialect != "anthropic":
        updates["OPENAI_API_KEY"] = provider_key
        updates["CUSTOM_API_KEY"] = provider_key
    if slug == "custom" and dialect == "anthropic":
        updates["ANTHROPIC_API_KEY"] = provider_key

if base_url:
    if dialect == "anthropic":
        updates["ANTHROPIC_BASE_URL"] = base_url
    else:
        updates["OPENAI_BASE_URL"] = base_url
        updates["OPENAI_API_BASE"] = base_url
        if "deepseek.com" in base_url.lower():
            updates["DEEPSEEK_BASE_URL"] = base_url

upsert_env(updates, removals=removals)

def update_config_yaml():
    if not slug and not model and not base_url:
        return
    desired = {}
    if model:
        desired["default"] = model
    if slug:
        desired["provider"] = slug
    if base_url:
        desired["base_url"] = base_url
    if not desired:
        return

    raw = ""
    if os.path.exists(cfg_path):
        with open(cfg_path, "r", encoding="utf-8", errors="replace") as f:
            raw = f.read()

    lines = raw.splitlines()
    # Find top-level `model:` block
    start = None
    end = len(lines)
    for i, line in enumerate(lines):
        if re.match(r"^model\s*:\s*(#.*)?$", line):
            start = i
            break
        if re.match(r"^model\s*:\s*\S+", line):
            # Convert inline scalar `model: foo` into structured mapping block
            start = i
            end = i + 1
            break

    def ystr(v: str) -> str:
        return json.dumps(v, ensure_ascii=False)

    if start is None:
        if lines and lines[-1].strip() != "":
            lines.append("")
        lines.append("model:")
        for k in ("default", "provider", "base_url"):
            if k in desired:
                lines.append(f"  {k}: {ystr(desired[k])}")
    else:
        if end == len(lines):
            for j in range(start + 1, len(lines)):
                stripped = lines[j].strip()
                if stripped == "" or stripped.startswith("#"):
                    continue
                if not lines[j].startswith((" ", "\t")):
                    end = j
                    break
        block = lines[start + 1:end]
        # Replace/keep existing child keys inside `model:` block
        new_block = []
        written = set()
        for bl in block:
            m = re.match(r"^(\s+)([A-Za-z_][A-Za-z0-9_]*)\s*:", bl)
            if m:
                indent, key = m.group(1), m.group(2)
                if key in desired:
                    if key not in written:
                        new_block.append(f"{indent}{key}: {ystr(desired[key])}")
                        written.add(key)
                    continue
            new_block.append(bl)
        for k in ("default", "provider", "base_url"):
            if k in desired and k not in written:
                new_block.append(f"  {k}: {ystr(desired[k])}")
        lines = lines[:start] + ["model:"] + new_block + lines[end:]

    fd, tmp_name = tempfile.mkstemp(dir=os.path.dirname(cfg_path), prefix=".cfg.tmp.")
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as f:
            f.write("\n".join(lines).rstrip("\n") + "\n")
        os.chmod(tmp_name, 0o600)
        os.replace(tmp_name, cfg_path)
    finally:
        if os.path.exists(tmp_name):
            os.unlink(tmp_name)

update_config_yaml()

# Record non-secret summary for UI inspection
summary_file = os.path.join(os.path.dirname(env_path), ".synced_provider")
with open(summary_file, "w", encoding="utf-8") as f:
    f.write(f"slug={slug}\n")
    f.write(f"model={model}\n")
    f.write(f"base_url={base_url}\n")
    f.write(f"has_key={'1' if bool(provider_key) else '0'}\n")
    f.write(f"env_name={provider_env}\n")

print(f"OK: Sinkronisasi provider selesai (provider={slug or 'auto'}, model={model or 'auto'}, base_url={base_url or 'default'}, key={'set' if provider_key else 'unchanged'}).")
PYEOF
else
  # Minimal POSIX fallback before python3 is installed
  set_env_kv() {
    local k="$1"
    local v="$2"
    local tmp
    tmp="$(mktemp)"
    awk -v key="$k" 'index($0, key "=") != 1' "$ENV_FILE" > "$tmp" || true
    printf "%s=%s\n" "$k" "$v" >> "$tmp"
    chmod 600 "$tmp" || true
    mv "$tmp" "$ENV_FILE"
  }
  [ -n "${HERMES_ANDROID_API_KEY:-}" ] && set_env_kv "API_SERVER_KEY" "$HERMES_ANDROID_API_KEY"
  set_env_kv "API_SERVER_HOST" "127.0.0.1"
  set_env_kv "API_SERVER_PORT" "8642"
  set_env_kv "API_SERVER_MODEL_NAME" "hermes-agent"
  if [ -n "${HERMES_ANDROID_PROVIDER_ENV:-}" ] && [ -n "${HERMES_ANDROID_PROVIDER_KEY:-}" ]; then
    set_env_kv "$HERMES_ANDROID_PROVIDER_ENV" "$HERMES_ANDROID_PROVIDER_KEY"
  fi
  [ -n "${HERMES_ANDROID_PROVIDER_BASE_URL:-}" ] && set_env_kv "OPENAI_BASE_URL" "$HERMES_ANDROID_PROVIDER_BASE_URL"
  echo "OK: Sinkronisasi .env dasar selesai (python3 belum tersedia untuk config.yaml)."
fi
