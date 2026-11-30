/*
 * ES2020 이후 문법·API 목록 — 배포 JS 시험(es2020.test.mjs)과 에디터 묶음 빌드(tools/editor-bundle/downlevel.mjs)가 함께 쓴다.
 * 지원 브라우저(README: Chrome·Edge 80, Firefox 74, Safari 13.1)에 없는 것. 새 ECMAScript 판이 나오면 여기에 더한다.
 * 주석·문자열을 지운 코드에 쓴다. Intl.Segmenter 처럼 보통 있는지 확인하고 쓰는 API 는 넣지 않는다(실제 동작은 크롬 80 실행 확인으로 본다).
 */
export const AFTER_ES2020 = [
  // ES2021
  [/\b\d+_\d/, 'numeric separator (ES2021)'],
  [/(\?\?|\|\||&&)=/, 'logical assignment (ES2021)'],
  [/\.replaceAll\(/, 'String#replaceAll (ES2021)'],
  [/\bPromise\.any\(/, 'Promise.any (ES2021)'],
  [/\bAggregateError\b/, 'AggregateError (ES2021)'],
  [/\bnew WeakRef\(|\bFinalizationRegistry\b/, 'WeakRef / FinalizationRegistry (ES2021)'],
  // ES2022
  [/\.at\(/, 'Array#at / String#at (ES2022)'],
  [/\bObject\.hasOwn\(/, 'Object.hasOwn (ES2022)'],
  [/^\s*(static\s+)?#[A-Za-z_]/m, 'private class member (ES2022)'],
  [/\bstatic\s*\{/, 'static block (ES2022)'],
  [/\bstructuredClone\(/, 'structuredClone (Chrome 98)'],
  // ES2023
  [/\.findLast(Index)?\(/, 'Array#findLast (ES2023)'],
  [/\.(toSorted|toReversed|toSpliced)\(/, 'change-array-by-copy (ES2023)'],
  // ES2024
  [/\b(Object|Map)\.groupBy\(/, 'Object.groupBy / Map.groupBy (ES2024)'],
  [/\bPromise\.withResolvers\(/, 'Promise.withResolvers (ES2024)'],
  [/\.(isWellFormed|toWellFormed)\(/, 'String#isWellFormed (ES2024)'],
  [/\bAtomics\.waitAsync\b/, 'Atomics.waitAsync (ES2024)'],
  // ES2025
  [/\.(union|intersection|symmetricDifference|isSubsetOf|isSupersetOf|isDisjointFrom)\(/, 'Set methods (ES2025)'],
  [/\bIterator\.from\(/, 'Iterator helpers (ES2025)'],
  [/\bPromise\.try\(/, 'Promise.try (ES2025)'],
  [/\bArray\.fromAsync\(/, 'Array.fromAsync (ES2026)']
];
