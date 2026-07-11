#!/usr/bin/env bash
set -Eeuo pipefail

BASE_URL="${1:-http://127.0.0.1:${TOMCAT_PORT:-8080}}"
MAX_ATTEMPTS="${MAX_ATTEMPTS:-30}"
WAIT_SECONDS="${WAIT_SECONDS:-4}"

wait_for_url() {
  local url="$1"
  local description="$2"
  local attempt
  for ((attempt = 1; attempt <= MAX_ATTEMPTS; attempt++)); do
    if curl -fsS --max-time 10 "${url}" >/dev/null; then
      echo "[通过] ${description}: ${url}"
      return 0
    fi
    sleep "${WAIT_SECONDS}"
  done
  echo "[失败] ${description}: ${url}" >&2
  return 1
}

wait_for_url "${BASE_URL}/" "首页"
wait_for_url "${BASE_URL}/api/strategies?page=1&pageSize=1" "攻略列表 API"

trip_response="$(curl -fsS --max-time 10 "${BASE_URL}/api/trips?page=1&pageSize=1")"
if [[ "${trip_response}" != *'"code":200'* ]]; then
  echo "[失败] 行程列表 API 返回异常：${trip_response}" >&2
  exit 1
fi
echo "[通过] 行程列表 API"

echo "基础冒烟测试全部通过。AI 生成需使用有效 DEEPSEEK_API_KEY 单独验证。"
