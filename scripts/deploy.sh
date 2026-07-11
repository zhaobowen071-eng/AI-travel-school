#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
ENV_FILE="${PROJECT_DIR}/.env"

cd "${PROJECT_DIR}"

if [[ ! -f "${ENV_FILE}" ]]; then
  cp .env.example .env
  chmod 600 .env
  echo "已创建 .env。请填写 MYSQL_ROOT_PASSWORD 和 DEEPSEEK_API_KEY 后重新执行：" >&2
  echo "  vi ${ENV_FILE}" >&2
  exit 1
fi

read_env_value() {
  local key="$1"
  sed -n "s/^${key}=//p" "${ENV_FILE}" | tail -n 1 | tr -d '\r'
}

require_secret() {
  local key="$1"
  local value
  value="$(read_env_value "${key}")"
  if [[ -z "${value}" || "${value}" == *"请替换"* || "${value}" == *"your_"* ]]; then
    echo "错误：.env 中的 ${key} 尚未正确配置。" >&2
    exit 1
  fi
}

require_secret MYSQL_ROOT_PASSWORD
require_secret DEEPSEEK_API_KEY

DOCKER=(docker)
if ! docker info >/dev/null 2>&1; then
  if command -v sudo >/dev/null 2>&1 && sudo docker info >/dev/null 2>&1; then
    DOCKER=(sudo docker)
  else
    echo "错误：Docker 未运行或当前用户无权限。请先执行 scripts/aliyun-init.sh。" >&2
    exit 1
  fi
fi

"${DOCKER[@]}" compose config --quiet
"${DOCKER[@]}" compose up -d --build --remove-orphans

TOMCAT_PORT_VALUE="$(read_env_value TOMCAT_PORT)"
TOMCAT_PORT_VALUE="${TOMCAT_PORT_VALUE:-8080}"

if ! TOMCAT_PORT="${TOMCAT_PORT_VALUE}" "${SCRIPT_DIR}/smoke-test.sh" \
    "http://127.0.0.1:${TOMCAT_PORT_VALUE}"; then
  echo
  echo "部署未通过冒烟检查，最近日志如下：" >&2
  "${DOCKER[@]}" compose logs --tail=120 mysql tomcat >&2
  exit 1
fi

SERVER_IP="$(hostname -I 2>/dev/null | awk '{print $1}')"
SERVER_IP="${SERVER_IP:-服务器公网IP}"

echo
echo "部署成功。"
echo "访问地址：http://${SERVER_IP}:${TOMCAT_PORT_VALUE}/"
echo "查看状态：${DOCKER[*]} compose ps"
echo "查看日志：${DOCKER[*]} compose logs -f tomcat"
echo "停止服务：${DOCKER[*]} compose down（不会删除 MySQL 数据卷）"
