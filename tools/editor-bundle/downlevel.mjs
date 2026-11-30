// esbuild 의 --target=es2020 은 문법만 낮추고 ES2021+ API 호출은 그대로 둔다.
// 묶음 결과에서 그런 호출을 ES2020 으로 바꾸고, 바꾸지 못한 것이 남으면 실패한다.
import { readFileSync, writeFileSync } from 'node:fs';

// 배포 JS 시험과 같은 목록(src/test/js/es-after-2020.mjs) — 새 판 API 는 거기에 더한다
import { AFTER_ES2020 } from '../../src/test/js/es-after-2020.mjs';

const file = process.argv[2];
let src = readFileSync(file, 'utf8');
// 바꿀 대상은 앞에 . 이 없는 이름 하나(a.b.findLast( 같은 이어진 식은 그대로 두어 아래 검사가 실패로 알린다)
const ID = '(?<![\\w$.])([A-Za-z_$][\\w$]*)';
const rules = [
  // Object.hasOwn(o, k) → Object.prototype.hasOwnProperty.call(o, k)
  [/\bObject\.hasOwn\(/g, 'Object.prototype.hasOwnProperty.call('],
  // a.findLast(f) / a.findLastIndex(f) / a.at(i) → 같은 뜻의 도우미(콜백 인자·음수 번호까지 같음)
  [new RegExp(`${ID}\\.findLastIndex\\(`, 'g'), '__s2FindLastIndex($1,'],
  [new RegExp(`${ID}\\.findLast\\(`, 'g'), '__s2FindLast($1,'],
  [new RegExp(`${ID}\\.at\\(`, 'g'), '__s2At($1,']
];
const HELPERS = {
  __s2FindLastIndex: 'function __s2FindLastIndex(a,f,t){for(let i=a.length-1;i>=0;i--)if(f.call(t,a[i],i,a))return i;return -1}',
  __s2FindLast: 'function __s2FindLast(a,f,t){const i=__s2FindLastIndex(a,f,t);return i<0?void 0:a[i]}',
  __s2At: 'function __s2At(a,n){n=Math.trunc(n)||0;if(n<0)n+=a.length;return n<0||n>=a.length?void 0:typeof a==="string"?a.charAt(n):a[n]}'
};
// 바꾼 자리를 보여 준다 — Tiptap 을 올린 뒤 새 자리가 생기면 배열·문자열에 쓴 것이 맞는지(자체 메서드가 아닌지) 눈으로 확인한다
for (const [re, to] of rules) {
  src = src.replace(re, (match, ...args) => {
    const at = args[args.length - 2];
    console.log(`  rewrite: ${JSON.stringify(src.slice(Math.max(0, at - 40), at + match.length + 30))}`);
    return match.replace(new RegExp(re.source), to);
  });
}
// 쓴 도우미만 맨 앞 머리 주석 다음에 넣는다(findLast 는 findLastIndex 를 씀)
const used = Object.keys(HELPERS).filter((name) => src.includes(name + '('));
if (used.includes('__s2FindLast') && !used.includes('__s2FindLastIndex')) used.unshift('__s2FindLastIndex');
if (used.length) {
  const head = src.startsWith('/*') ? src.indexOf('*/') + 2 : 0;
  src = src.slice(0, head) + '\n' + used.map((name) => HELPERS[name]).join('\n') + '\n' + src.slice(head);
}

// 주석·문자열을 대강 지운 코드에서 찾는다(es2020.test.mjs 와 같은 방식)
const code = src
  .replace(/\/\*[\s\S]*?\*\//g, '')
  .replace(/`(?:\\[\s\S]|[^`\\])*`/g, '``')
  .replace(/'(?:\\.|[^'\\\n])*'/g, "''")
  .replace(/"(?:\\.|[^"\\\n])*"/g, '""');
const found = AFTER_ES2020.filter(([re]) => re.test(code)).map(([re, name]) => `${name}: ${code.match(re)[0]}`);
if (found.length) {
  console.error('ES2021+ syntax or API left in bundle — add a rewrite rule above or check the Tiptap update:\n  ' + found.join('\n  '));
  process.exit(1);
}
writeFileSync(file, src);
