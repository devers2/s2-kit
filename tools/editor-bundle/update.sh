#!/usr/bin/env bash
# Tiptap(에디터 묶음) 버전을 올린다 — @tiptap/* 를 모두 같은 버전으로 맞추고 묶음을 다시 만들어 확인까지 한다.
# 사용법: tools/editor-bundle/update.sh <버전|latest> [esbuild 버전|latest]
#   예) update.sh 3.35.1     update.sh latest latest
# 하는 일: package.json 버전 바꿈 → npm install(lock 갱신) → build.sh(ES2020 변환·검사, 라이선스, 크롬 80 실행 확인) → JS 시험
# 끝나면 출력되는 "다음 할 일" 을 따른다(README.ko.md "업데이트").
set -euo pipefail
cd "$(dirname "$0")"
TIPTAP=${1:?usage: update.sh <tiptap version|latest> [esbuild version|latest]}
[ "$TIPTAP" = latest ] && TIPTAP=$(npm view @tiptap/core version)
ESBUILD=${2:-}
[ "$ESBUILD" = latest ] && ESBUILD=$(npm view esbuild version)
BEFORE=$(node -p "require('./package.json').devDependencies['@tiptap/core']")

# @tiptap/* 는 서로 같은 버전이어야 한다(다르면 같은 확장이 두 번 묶이거나 스키마가 어긋남)
node -e '
const fs = require("fs"); const pkg = JSON.parse(fs.readFileSync("package.json", "utf8"));
for (const name of Object.keys(pkg.devDependencies)) if (name.startsWith("@tiptap/")) pkg.devDependencies[name] = process.argv[1];
if (process.argv[2]) pkg.devDependencies.esbuild = process.argv[2];
fs.writeFileSync("package.json", JSON.stringify(pkg, null, 2) + "\n");' "$TIPTAP" "$ESBUILD"
npm install --no-audit --no-fund --save-exact >/dev/null

# 한 버전으로 맞았는지 — 다른 @tiptap 패키지가 끌려 들어오면 여기서 멈춘다
node -e '
const lock = require("./package-lock.json"); const want = process.argv[1]; const bad = [];
for (const [path, info] of Object.entries(lock.packages)) {
  const m = path.match(/node_modules\/(@tiptap\/[^/]+)$/);
  if (m && info.version !== want) bad.push(m[1] + "@" + info.version);
}
if (bad.length) { console.error("mixed @tiptap versions: " + bad.join(", ")); process.exit(1); }' "$TIPTAP"

./build.sh
node --test --test-reporter=dot ../../src/test/js/*.test.mjs

cat <<MSG

Tiptap $BEFORE → $TIPTAP 묶음을 다시 만들고 확인했습니다. 다음 할 일:
  1. 위 "rewrite:" 줄에 새 자리가 있으면 배열·문자열에 쓴 것인지 본다(Tiptap 자체 객체의 .at( 이면 규칙을 고친다)
  2. Tiptap 변경 기록에서 s2.editor.js 가 쓰는 API(StarterKit 설정·명령·CharacterCount·Placeholder·Image)가 바뀌었는지 본다
     https://github.com/ueberdosis/tiptap/releases
  3. ./gradlew check, CHANGELOG(영·한)에 "Tiptap $BEFORE → $TIPTAP"
  4. 쓰는 프로젝트에서 실제 화면 확인 — 마당판: node scripts/legacy-browser-check.mjs --session <쿠키> --edit <멍석 번호>
MSG
