/*
 * S2Editor 중 DOM 이 필요 없는 함수 시험 (node --test). 에디터 자체(Tiptap)는 브라우저에서 확인한다.
 */
import { test } from 'node:test';
import assert from 'node:assert/strict';

import { S2Editor } from '../../main/resources/META-INF/resources/s2-kit/js/s2.editor.js';

test('safeLinkUrl adds https and keeps http, https and mailto', () => {
  assert.equal(S2Editor.safeLinkUrl('example.com/a?b=1'), 'https://example.com/a?b=1');
  assert.equal(S2Editor.safeLinkUrl('  http://example.com '), 'http://example.com');
  assert.equal(S2Editor.safeLinkUrl('//cdn.example.com/x'), 'https://cdn.example.com/x');
  assert.equal(S2Editor.safeLinkUrl('HTTPS://Example.com'), 'HTTPS://Example.com');
  assert.equal(S2Editor.safeLinkUrl('mailto:a@b.kr'), 'mailto:a@b.kr');
});

test('safeLinkUrl rejects other schemes and broken addresses', () => {
  for (const bad of ['javascript:alert(1)', 'JaVaScRiPt:x', 'data:text/html,x', 'ftp://a.b', '/relative', 'a b.com', '', null, 'mailto:nobody']) {
    assert.equal(S2Editor.safeLinkUrl(bad), null, String(bad));
  }
});

test('imageFiles keeps only image files', () => {
  const files = [{ name: 'a.png', type: 'image/png' }, { name: 'b.txt', type: 'text/plain' }, { name: 'c', type: '' }, { name: 'd.webp', type: 'image/webp' },
    { name: '20261204_101500.jpg', type: '' }];
  // 형식이 빈 파일은 확장자로 본다(안드로이드 "내 파일" 등)
  assert.deepEqual(S2Editor.imageFiles({ files }).map((f) => f.name), ['a.png', 'd.webp', '20261204_101500.jpg']);
  assert.deepEqual(S2Editor.imageFiles(null), []);
  assert.deepEqual(S2Editor.imageFiles({}), []);
});

test('isEmptyHtml ignores empty paragraphs and spaces but not images', () => {
  assert.equal(S2Editor.isEmptyHtml('<p></p>'), true);
  assert.equal(S2Editor.isEmptyHtml('<p>&nbsp; </p><p><br></p>'), true);
  assert.equal(S2Editor.isEmptyHtml(''), true);
  assert.equal(S2Editor.isEmptyHtml('<p>a</p>'), false);
  assert.equal(S2Editor.isEmptyHtml('<p><img src="/files/1.jpg"></p>'), false);
});
