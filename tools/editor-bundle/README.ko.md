# 에디터 묶음(Tiptap) — 만들기와 업데이트

[English](./README.md) | **한국어**

`s2.editor.js` 는 여기서 Tiptap(MIT 확장만)으로 만든 ES2020 파일 하나 `js/vendor/tiptap.bundle.js` 를 불러 씁니다.
묶음 파일은 손으로 고치지 않고 아래 스크립트로만 다시 만듭니다.

| 파일 | 하는 일 |
| --- | --- |
| `package.json` / `package-lock.json` | 정확한 버전(`@tiptap/*` 는 모두 같은 버전) |
| `entry.mjs` | 묶음이 내보내는 것(확장을 더하려면 여기에 넣고 `s2.editor.js` 에서 씀) |
| `build.sh` | esbuild → `downlevel.mjs` → `licenses.mjs` → `verify-legacy.mjs` |
| `downlevel.mjs` | ES2021 이후 호출 몇 개를 도우미로 바꾸고 바꾼 자리를 출력, `src/test/js/es-after-2020.mjs` 항목이 남으면 실패 |
| `licenses.mjs` | 묶인 패키지가 모두 MIT 인지 확인하고 `tiptap.bundle.LICENSES.txt` 를 씀 |
| `verify-legacy.mjs` | 지원 하한인 Chromium 80 에서 CDP 로 에디터를 실제로 돌려 봄 |
| `legacy-chrome.sh` | Chromium 80 을 `~/.cache/legacy-chrome/80` 에 한 번 받아 둠 |
| `update.sh` | Tiptap(원하면 esbuild 도) 버전을 올리고 위 과정을 모두 돌림 |

## 업데이트

```bash
tools/editor-bundle/legacy-chrome.sh          # 장비마다 한 번
tools/editor-bundle/update.sh latest          # 또는 버전: update.sh 3.35.1, esbuild 도: update.sh latest latest
```

끝나면 출력되는 "다음 할 일" 을 따릅니다.

1. **새 `rewrite:` 줄** — 배열·문자열에 쓴 호출인지 봅니다. Tiptap 자체 객체의 `.at(` 메서드라면 `downlevel.mjs` 규칙을 고칩니다.
2. **변경 기록**(https://github.com/ueberdosis/tiptap/releases) — `s2.editor.js` 가 쓰는 API 를 봅니다. StarterKit 설정(`heading`·`link`), 명령(`toggleBold`·`toggleHeading`·`setLink`·`insertContent` …), `CharacterCount`·`Placeholder`·`Image`.
3. `./gradlew check`, CHANGELOG(영·한)에 "Tiptap A → B" 한 줄.
4. 쓰는 프로젝트에서 실제 화면 확인(마당판: `node scripts/legacy-browser-check.mjs --session <쿠키> --edit <멍석 번호>`).

빌드가 실패하면:

- `ES2021+ syntax or API left in bundle` — 새 API 가 들어왔습니다. 같은 뜻의 도우미로 바꾸는 규칙을 `downlevel.mjs` 에 더하거나, Tiptap 이 있는지 확인하고 쓰는 경우라면 확인 뒤 기록합니다.
- `license is …, not MIT` — 새 의존이 MIT 가 아닙니다. 묶기 전에 정합니다.
- `mixed @tiptap versions` — 어떤 패키지가 다른 `@tiptap/*` 버전을 끌고 왔습니다. 버전을 맞춥니다.
- `verify-legacy.mjs` FAIL — Chromium 80 에서 에디터가 돌지 않습니다. 출력된 결과·오류로 위치를 찾습니다.
