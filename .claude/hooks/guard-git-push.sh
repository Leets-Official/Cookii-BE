#!/usr/bin/env bash
# git push 가드: force push, main/develop 직접 push 차단 + push 전 빌드 확인
# exit 2 = 차단 (stderr가 Claude에게 전달됨)

input=$(cat)
cmd=$(printf '%s' "$input" | grep -oE '"command"[[:space:]]*:[[:space:]]*"(\\.|[^"\\])*"' | head -n 1 \
  | sed -E 's/^"command"[[:space:]]*:[[:space:]]*"//; s/"$//')

# 명령을 구분자(; && || | 줄바꿈) 단위로 나눠 git push 부분만 추출
pushes=$(printf '%s\n' "$cmd" | sed 's/\\n/;/g' | tr ';&|' '\n\n\n' \
  | grep -E '^[[:space:]]*git([[:space:]]+-C[[:space:]]+[^[:space:]]+)?[[:space:]]+push([[:space:]]|$)')
[ -z "$pushes" ] && exit 0

block() {
  echo "차단: $1" >&2
  exit 2
}

cd "${CLAUDE_PROJECT_DIR:-.}" || block "프로젝트 폴더로 이동할 수 없습니다."
branch=$(git branch --show-current)

set -f
while IFS= read -r line; do
  args=$(printf '%s' "$line" | sed -E 's/^.*[[:space:]]push//; s/\\"//g' | tr -d "\"'")
  positional=0
  for arg in $args; do
    case "$arg" in
      -f|--force|--force-with-lease*|--mirror|+*) block "force push는 금지입니다." ;;
      --all) block "--all push는 main/develop을 포함합니다." ;;
      -*) continue ;;
    esac
    positional=$((positional + 1))
    case "${arg##*:}" in
      main|develop|refs/heads/main|refs/heads/develop) block "main/develop 직접 push는 금지입니다. PR을 사용하세요." ;;
      HEAD) case "$branch" in main|develop) block "현재 브랜치($branch)는 직접 push할 수 없습니다." ;; esac ;;
    esac
  done
  # refspec 없이 push하면 현재 브랜치가 올라간다
  if [ "$positional" -le 1 ]; then
    case "$branch" in main|develop) block "현재 브랜치($branch)는 직접 push할 수 없습니다." ;; esac
  fi
done <<EOF
$pushes
EOF

if ! log=$(./gradlew build -q 2>&1); then
  printf '%s\n' "$log" | tail -n 30 >&2
  block "빌드가 실패해 push할 수 없습니다."
fi
exit 0
