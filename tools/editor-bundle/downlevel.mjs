// esbuild 의 --target=es2020 은 문법만 낮추고 ES2021+ API 호출은 그대로 둔다.
// 묶음 결과에서 그런 호출을 ES2020 으로 바꾸고, 바꾸지 못한 것이 남으면 실패한다.
import { readFileSync, writeFileSync } from 'node:fs';

const file = process.argv[2];
let src = readFileSync(file, 'utf8');
const ID = '([A-Za-z_$][\\w$]*)';
const rules = [
  // Object.hasOwn(o, k) → Object.prototype.hasOwnProperty.call(o, k)
  [/\bObject\.hasOwn\(/g, 'Object.prototype.hasOwnProperty.call('],
  // a.findLast(f) → a.slice().reverse().find(f)  (배열에만 쓰임 — 원본 배열은 바꾸지 않음)
  [new RegExp(`\\b${ID}\\.findLast\\(`, 'g'), '$1.slice().reverse().find('],
  // a.at(-1) → a[a.length-1]
  [new RegExp(`\\b${ID}\\.at\\(-1\\)`, 'g'), '$1[$1.length-1]']
];
for (const [re, to] of rules) src = src.replace(re, to);

const left = [/\bObject\.hasOwn\(/, /\.findLast(Index)?\(/, /\.at\(/, /\.replaceAll\(/, /\bstructuredClone\(/, /\bPromise\.any\(/];
const found = left.filter((re) => re.test(src));
if (found.length) {
  console.error('ES2021+ API left in bundle:', found.map(String).join(', '));
  process.exit(1);
}
writeFileSync(file, src);
