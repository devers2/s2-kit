# Editor bundle (Tiptap) — build and update

**English** | [한국어](./README.ko.md)

`s2.editor.js` loads `js/vendor/tiptap.bundle.js`, a single ES2020 file made here from Tiptap (MIT extensions only).
Never edit the bundle by hand; rebuild it with the scripts below.

| File | Role |
| --- | --- |
| `package.json` / `package-lock.json` | Exact versions (all `@tiptap/*` must be the same version) |
| `entry.mjs` | What the bundle exports (add an extension here, then use it in `s2.editor.js`) |
| `build.sh` | esbuild → `downlevel.mjs` → `licenses.mjs` → `verify-legacy.mjs` |
| `downlevel.mjs` | Rewrites a few ES2021+ calls to helpers, prints each rewrite, fails if any item of `src/test/js/es-after-2020.mjs` is left |
| `licenses.mjs` | Checks that every bundled package is MIT and writes `tiptap.bundle.LICENSES.txt` |
| `verify-legacy.mjs` | Runs the editor in Chromium 80 (the oldest supported browser) through CDP |
| `legacy-chrome.sh` | Downloads Chromium 80 once to `~/.cache/legacy-chrome/80` |
| `update.sh` | Updates Tiptap (and optionally esbuild) and runs everything above |

## Update

```bash
tools/editor-bundle/legacy-chrome.sh          # once per machine
tools/editor-bundle/update.sh latest          # or a version: update.sh 3.35.1; esbuild too: update.sh latest latest
```

Then follow the "next steps" it prints:

1. **New `rewrite:` lines** — check that each is an array or string call. If Tiptap has its own `.at(` method, change the rule in `downlevel.mjs`.
2. **Release notes** (https://github.com/ueberdosis/tiptap/releases) — check the APIs `s2.editor.js` uses: StarterKit options (`heading`, `link`), commands (`toggleBold`, `toggleHeading`, `setLink`, `insertContent`…), `CharacterCount`, `Placeholder`, `Image`.
3. `./gradlew check`, and a CHANGELOG line (English and Korean) "Tiptap A → B".
4. In a project that uses it, check the real screen (madangpan: `node scripts/legacy-browser-check.mjs --session <cookie> --edit <post id>`).

When a build fails:

- `ES2021+ syntax or API left in bundle` — a new API appeared. Add a rewrite rule (helper with the same semantics) to `downlevel.mjs`, or, if Tiptap only uses it after checking that it exists, review and note it.
- `license is …, not MIT` — a new dependency is not MIT; decide before bundling.
- `mixed @tiptap versions` — some package pulled another `@tiptap/*` version; align them.
- `verify-legacy.mjs` FAIL — the editor does not run in Chromium 80; the printed result and errors show where.
