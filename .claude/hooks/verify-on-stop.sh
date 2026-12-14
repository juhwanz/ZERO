#!/bin/sh
# Stop 훅: 코드가 바뀐 상태로 Claude가 작업을 끝내려 하면 ./gradlew check를 강제한다.
# - 바뀐 코드가 없거나, 같은 변경이 이미 검증됐으면 건너뛴다.
# - 실패하면 exit 2로 종료를 막고 실패 내용을 Claude에게 돌려준다.
input=$(cat)
[ "$(printf '%s' "$input" | jq -r '.stop_hook_active // false')" = "true" ] && exit 0
cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0

paths="src build.gradle settings.gradle"
fingerprint=$( {
  git diff HEAD -- $paths
  git ls-files --others --exclude-standard -- $paths | while IFS= read -r f; do echo "$f"; cat "$f"; done
} | shasum | cut -d' ' -f1)
empty=$(printf '' | shasum | cut -d' ' -f1)
[ "$fingerprint" = "$empty" ] && exit 0

stamp=build/.verified-on-stop
[ -f "$stamp" ] && [ "$(cat "$stamp")" = "$fingerprint" ] && exit 0

if out=$(./gradlew check -q 2>&1); then
  mkdir -p build && echo "$fingerprint" > "$stamp"
  exit 0
fi
echo "./gradlew check 실패. 고친 뒤에 작업을 끝내세요:" >&2
printf '%s\n' "$out" | grep -v 'Sharing is only supported' | tail -40 >&2
exit 2
