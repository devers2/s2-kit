/*
 * S2Image 중 DOM 이 필요 없는 함수 시험 (node --test). 실제 줄이기(canvas)는 브라우저에서 확인한다.
 */
import { test } from 'node:test';
import assert from 'node:assert/strict';

import { S2Image } from '../../main/resources/META-INF/resources/s2-kit/js/s2.image.js';

test('isImage trusts the type and falls back to the extension when the type is missing', () => {
  assert.equal(S2Image.isImage({ name: 'a.bin', type: 'image/png' }), true);
  assert.equal(S2Image.isImage({ name: 'IMG_0001.HEIC', type: '' }), true);
  assert.equal(S2Image.isImage({ name: 'photo.JPG', type: 'application/octet-stream' }), true);
  assert.equal(S2Image.isImage({ name: 'a.jpg', type: 'text/plain' }), false);
  assert.equal(S2Image.isImage({ name: 'notes.txt', type: '' }), false);
  assert.equal(S2Image.isImage({ name: 'noext', type: '' }), false);
  assert.equal(S2Image.isImage(null), false);
});

test('imageFiles picks images from files of an input or DataTransfer', () => {
  const files = [{ name: 'a.png', type: 'image/png' }, { name: 'b.txt', type: 'text/plain' }, { name: 'c.heic', type: '' }];
  assert.deepEqual(S2Image.imageFiles({ files }).map((f) => f.name), ['a.png', 'c.heic']);
  assert.deepEqual(S2Image.imageFiles(null), []);
  assert.deepEqual(S2Image.imageFiles({}), []);
});

test('jpegName replaces only the last extension', () => {
  assert.equal(S2Image.jpegName('IMG_0001.HEIC'), 'IMG_0001.jpg');
  assert.equal(S2Image.jpegName('a.b.png'), 'a.b.jpg');
  assert.equal(S2Image.jpegName('noext'), 'noext.jpg');
  assert.equal(S2Image.jpegName(''), 'image.jpg');
  assert.equal(S2Image.jpegName(undefined), 'image.jpg');
});

test('shrink returns the original when it cannot draw (no DOM, not an image, GIF)', async () => {
  const photo = { name: 'a.jpg', type: 'image/jpeg', size: 5_000_000 };
  assert.equal(await S2Image.shrink(photo), photo);
  const text = { name: 'a.txt', type: 'text/plain', size: 10 };
  assert.equal(await S2Image.shrink(text), text);
  const gif = { name: 'a.gif', type: 'image/gif', size: 10 };
  assert.equal(await S2Image.shrink(gif), gif);
});
