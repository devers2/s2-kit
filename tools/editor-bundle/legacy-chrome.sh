#!/usr/bin/env bash
# 지원 브라우저 하한(README: Chrome 80)의 Chromium 을 받아 둔다 — verify-legacy.mjs 가 쓴다. sudo 불필요.
# 위치: ~/.cache/legacy-chrome/80/chrome-linux/chrome (다른 저장소의 구버전 브라우저 확인과 같은 곳)
set -euo pipefail
C=~/.cache/legacy-chrome
REV=722269 # Chromium 80.0.3987.0 (722274 은 스냅샷이 없음)
if [ ! -x "$C/80/chrome-linux/chrome" ]; then
  mkdir -p "$C/80"
  curl -sSLo "$C/80.zip" "https://storage.googleapis.com/chromium-browser-snapshots/Linux_x64/$REV/chrome-linux.zip"
  unzip -q "$C/80.zip" -d "$C/80" && rm "$C/80.zip"
fi
# Ubuntu 24.04 등 libXss 가 없으면 패키지를 풀어서 쓴다
if [ ! -f "$C/lib/usr/lib/x86_64-linux-gnu/libXss.so.1" ]; then
  (cd "$C" && apt-get download libxss1 >/dev/null && dpkg -x libxss1_*.deb lib && rm libxss1_*.deb)
fi
LD_LIBRARY_PATH="$C/lib/usr/lib/x86_64-linux-gnu" "$C/80/chrome-linux/chrome" --version
