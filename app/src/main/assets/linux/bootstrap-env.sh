#!/usr/bin/env bash
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive
export LC_ALL=C.UTF-8
export LANG=C.UTF-8
export HOME=/root
export PATH="/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"

echo "[1/4] Menyiapkan direktori dasar & DNS Ubuntu..."
mkdir -p /tmp /var/tmp /root/.hermes /root/.local/bin /opt /workspace \
  /var/lib/apt/lists/partial /var/cache/apt/archives/partial /var/lib/dpkg/updates
chmod 1777 /tmp /var/tmp || true

cat > /etc/resolv.conf <<'EOF'
nameserver 8.8.8.8
nameserver 1.1.1.1
nameserver 9.9.9.9
EOF

if ! grep -q "localhost" /etc/hosts 2>/dev/null; then
  cat > /etc/hosts <<'EOF'
127.0.0.1 localhost
::1       localhost ip6-localhost ip6-loopback
EOF
fi

# Prevent apt sandbox permission issues under PRoot fake-root
cat > /etc/apt/apt.conf.d/99hermes-mobile <<'EOF'
APT::Sandbox::User "root";
Acquire::Retries "3";
DPkg::Options { "--force-confdef"; "--force-confold"; };
EOF

echo "[2/4] Memperbaiki status dpkg (jika ada) & memperbarui indeks apt..."
dpkg --configure -a || true
apt-get update -o Acquire::http::Timeout=30 -o Acquire::https::Timeout=30

echo "[3/4] Memasang dependensi inti Linux (curl, git, build tools, SSL, C++)..."
apt-get install -y --no-install-recommends \
  ca-certificates \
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

echo "[4/4] Membersihkan cache apt & menyimpan penanda..."
apt-get clean
rm -rf /var/lib/apt/lists/*
update-ca-certificates || true
touch /root/.hermes/.deps_ready
echo "Selesai! Lingkungan Ubuntu 24.04 siap untuk memasang Hermes Agent."
