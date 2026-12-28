#!/usr/bin/env bash
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive
export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export PATH="/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"

echo "[1/4] Menyiapkan direktori dasar, DNS & hosts Ubuntu..."
mkdir -p /tmp /var/tmp /root/.hermes /root/.local/bin /opt /workspace /etc/profile.d \
  /var/lib/apt/lists/partial /var/cache/apt/archives/partial /var/lib/dpkg/updates
chmod 1777 /tmp /var/tmp || true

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

# Prevent apt sandbox permission issues under PRoot fake-root
mkdir -p /etc/apt/apt.conf.d
cat > /etc/apt/apt.conf.d/99hermes-mobile <<'EOF'
APT::Sandbox::User "root";
Acquire::Retries "3";
DPkg::Options { "--force-confdef"; "--force-confold"; };
EOF

echo "[2/4] Memperbaiki status dpkg (jika ada) & memperbarui indeks apt..."
dpkg --configure -a || true
if ! apt-get update -o Acquire::http::Timeout=30 -o Acquire::https::Timeout=30; then
  echo "INFO: apt-get update gagal, mencoba ulang dengan ForceIPv4..."
  apt-get update -o Acquire::ForceIPv4=true -o Acquire::http::Timeout=30 -o Acquire::https::Timeout=30
fi

echo "[3/4] Memasang dependensi inti Linux (ca-certificates, openssl, curl, git, build tools)..."
apt-get install -y --no-install-recommends \
  ca-certificates \
  openssl \
  curl \
  wget \
  git \
  bash \
  coreutils \
  findutils \
  tar \
  gzip \
  xz-utils \
  unzip \
  procps \
  jq \
  libatomic1 \
  libstdc++6 \
  libgcc-s1 \
  libffi-dev \
  libssl-dev \
  zlib1g-dev \
  pkg-config \
  gcc \
  g++ \
  make

echo "[4/4] Memverifikasi sertifikat TLS & membersihkan cache apt..."
if [ ! -s /etc/ssl/certs/ca-certificates.crt ]; then
  echo "INFO: Membangun ulang bundle CA (/etc/ssl/certs/ca-certificates.crt)..."
  update-ca-certificates --fresh
fi
if [ ! -s /etc/ssl/certs/ca-certificates.crt ]; then
  echo "ERROR: /etc/ssl/certs/ca-certificates.crt tetap kosong setelah update-ca-certificates." >&2
  exit 1
fi

cat > /etc/profile.d/hermes-tls.sh <<'EOF'
export GIT_SSL_CAINFO=/etc/ssl/certs/ca-certificates.crt
export SSL_CERT_FILE=/etc/ssl/certs/ca-certificates.crt
export SSL_CERT_DIR=/etc/ssl/certs
export CURL_CA_BUNDLE=/etc/ssl/certs/ca-certificates.crt
export REQUESTS_CA_BUNDLE=/etc/ssl/certs/ca-certificates.crt
EOF
chmod 644 /etc/profile.d/hermes-tls.sh || true

apt-get clean
rm -rf /var/lib/apt/lists/*
touch /root/.hermes/.deps_ready
echo "Selesai! Lingkungan Ubuntu 24.04 siap untuk memasang Hermes Agent."
