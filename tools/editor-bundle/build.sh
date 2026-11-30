#!/usr/bin/env bash
# Tiptap 을 ES2020 파일 하나로 묶는다 — 버전은 package.json(정확한 버전)·package-lock.json 이 고정한다.
# 사용법: tools/editor-bundle/build.sh   (Node.js 18+)
set -euo pipefail
cd "$(dirname "$0")"
OUT=../../src/main/resources/META-INF/resources/s2-kit/js/vendor/tiptap.bundle.js
[ -d node_modules/@tiptap/core ] && [ package-lock.json -ot node_modules/.package-lock.json ] || npm ci
VERSION=$(node -p "JSON.parse(require('fs').readFileSync('node_modules/@tiptap/core/package.json','utf8')).version")
META=$(mktemp)
trap 'rm -f "$META"' EXIT
npx esbuild entry.mjs --bundle --metafile="$META" --format=esm --target=es2020 --minify --legal-comments=eof \
  --banner:js="/*! Tiptap ${VERSION} (MIT, https://tiptap.dev) + ProseMirror (MIT) — bundled for s2.editor.js by tools/editor-bundle; licenses in tiptap.bundle.LICENSES.txt. Do not edit. */" \
  --outfile="$OUT"
node downlevel.mjs "$OUT"
node licenses.mjs "$META" "${OUT%.js}.LICENSES.txt"
echo "built: $OUT ($(wc -c < "$OUT") bytes, gzip $(gzip -c "$OUT" | wc -c) bytes)"
