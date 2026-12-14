#!/bin/sh
# 앱을 실제로 띄워 확인한다: DB 기동 → jar 빌드 → 앱 실행 → 헬스 체크 → 종료.
# 사용: ./scripts/smoke.sh   (Docker 필요, 포트 18080)
set -eu
cd "$(dirname "$0")/.."

PORT="${ZERO_PORT:-18080}"
LOG="build/smoke-app.log"

docker compose up -d --wait
./gradlew -q bootJar
JAR=$(ls build/libs/*.jar | grep -v -- '-plain' | head -1)

mkdir -p build
java -jar "$JAR" --server.port="$PORT" > "$LOG" 2>&1 &
APP_PID=$!
trap 'kill $APP_PID 2>/dev/null || true' EXIT

for _ in $(seq 1 60); do
  if curl -fsS "http://127.0.0.1:$PORT/actuator/health" > build/smoke-health.json 2>/dev/null; then
    break
  fi
  if ! kill -0 $APP_PID 2>/dev/null; then
    echo "앱이 시작 중에 종료됐습니다. 로그: $LOG" >&2
    tail -40 "$LOG" >&2
    exit 1
  fi
  sleep 1
done

if ! grep -q '"status":"UP"' build/smoke-health.json 2>/dev/null; then
  echo "헬스 체크 실패. 응답: $(cat build/smoke-health.json 2>/dev/null)" >&2
  tail -40 "$LOG" >&2
  exit 1
fi

echo "smoke OK: $(cat build/smoke-health.json)"
