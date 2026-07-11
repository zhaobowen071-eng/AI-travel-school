#!/usr/bin/env bash
set -Eeuo pipefail

APP_PORT="${APP_PORT:-8080}"

if [[ "${EUID}" -eq 0 ]]; then
  SUDO=()
  TARGET_USER="${SUDO_USER:-root}"
else
  command -v sudo >/dev/null 2>&1 || {
    echo "错误：请安装 sudo，或使用 root 用户执行本脚本。" >&2
    exit 1
  }
  SUDO=(sudo)
  TARGET_USER="${USER}"
fi

if [[ ! -r /etc/os-release ]]; then
  echo "错误：无法识别 Linux 发行版。" >&2
  exit 1
fi

# shellcheck disable=SC1091
source /etc/os-release
OS_ID="${ID:-unknown}"

install_alinux3() {
  "${SUDO[@]}" dnf -y install wget curl git dnf-plugins-core
  "${SUDO[@]}" wget -qO /etc/yum.repos.d/docker-ce.repo \
    http://mirrors.cloud.aliyuncs.com/docker-ce/linux/centos/docker-ce.repo
  "${SUDO[@]}" sed -i \
    's|https://download.docker.com|http://mirrors.cloud.aliyuncs.com/docker-ce|g; s|https://mirrors.aliyun.com|http://mirrors.cloud.aliyuncs.com|g' \
    /etc/yum.repos.d/docker-ce.repo
  "${SUDO[@]}" dnf -y install dnf-plugin-releasever-adapter --repo alinux3-plus
  "${SUDO[@]}" dnf -y install \
    docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
}

install_rpm_family() {
  "${SUDO[@]}" dnf -y install dnf-plugins-core curl git
  "${SUDO[@]}" dnf config-manager --add-repo \
    https://download.docker.com/linux/centos/docker-ce.repo
  "${SUDO[@]}" dnf -y install \
    docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
}

install_ubuntu() {
  "${SUDO[@]}" apt-get update
  "${SUDO[@]}" apt-get install -y ca-certificates curl git
  "${SUDO[@]}" install -m 0755 -d /etc/apt/keyrings
  "${SUDO[@]}" curl -fsSL https://download.docker.com/linux/ubuntu/gpg \
    -o /etc/apt/keyrings/docker.asc
  "${SUDO[@]}" chmod a+r /etc/apt/keyrings/docker.asc
  local arch codename
  arch="$(dpkg --print-architecture)"
  codename="${VERSION_CODENAME}"
  echo "deb [arch=${arch} signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu ${codename} stable" \
    | "${SUDO[@]}" tee /etc/apt/sources.list.d/docker.list >/dev/null
  "${SUDO[@]}" apt-get update
  "${SUDO[@]}" apt-get install -y \
    docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
}

if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1; then
  echo "Docker Engine 与 Compose 已安装，跳过安装步骤。"
else
  case "${OS_ID}" in
    alinux)
      install_alinux3
      ;;
    centos|rhel|rocky|almalinux)
      install_rpm_family
      ;;
    ubuntu)
      install_ubuntu
      ;;
    *)
      echo "错误：暂不支持 ${PRETTY_NAME:-${OS_ID}}。" >&2
      echo "请按 Docker 官方文档安装 Engine 与 Compose 插件后重新执行。" >&2
      exit 1
      ;;
  esac
fi

"${SUDO[@]}" systemctl enable --now docker

if [[ "${TARGET_USER}" != "root" ]]; then
  "${SUDO[@]}" usermod -aG docker "${TARGET_USER}"
fi

if command -v firewall-cmd >/dev/null 2>&1 \
    && "${SUDO[@]}" systemctl is-active --quiet firewalld; then
  "${SUDO[@]}" firewall-cmd --permanent --add-port="${APP_PORT}/tcp"
  "${SUDO[@]}" firewall-cmd --reload
fi

"${SUDO[@]}" docker version >/dev/null
"${SUDO[@]}" docker compose version

echo
echo "服务器初始化完成。"
echo "请在阿里云 ECS 安全组入方向开放 TCP ${APP_PORT}。"
if [[ "${TARGET_USER}" != "root" ]]; then
  echo "用户 ${TARGET_USER} 已加入 docker 组，重新登录 SSH 后可免 sudo 使用 Docker。"
fi
