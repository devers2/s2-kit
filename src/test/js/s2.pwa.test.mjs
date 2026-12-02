/*
 * S2Pwa 시험 (node --test). window 의 이벤트만 흉내 낸다 — 모듈을 불러오는 순간 beforeinstallprompt 를 잡기 시작한다.
 */
import { test } from 'node:test';
import assert from 'node:assert/strict';

const handlers = {};
globalThis.window = {
  addEventListener: (type, handler) => { handlers[type] = handler; },
  matchMedia: () => ({ matches: false })
};
const { S2Pwa } = await import('../../main/resources/META-INF/resources/s2-kit/js/s2.pwa.js');

/** 설치 창 흉내 — outcome 은 사용자가 고른 결과 */
const fakePrompt = (outcome) => {
  const event = { prevented: false, prompted: 0 };
  event.preventDefault = () => { event.prevented = true; };
  event.prompt = async () => { event.prompted++; };
  event.userChoice = Promise.resolve({ outcome });
  return event;
};

test('install is unavailable until the browser offers it', async () => {
  assert.equal(S2Pwa.canInstall(), false);
  assert.equal(await S2Pwa.install(), 'unavailable');
});

test('keeps the offer, tells listeners and uses it once', async () => {
  const seen = [];
  const stop = S2Pwa.onInstallable((can) => seen.push(can));
  const event = fakePrompt('accepted');
  handlers.beforeinstallprompt(event);
  assert.equal(event.prevented, true);
  assert.equal(S2Pwa.canInstall(), true);
  assert.equal(await S2Pwa.install(), 'accepted');
  assert.equal(event.prompted, 1);
  assert.equal(S2Pwa.canInstall(), false);
  assert.equal(await S2Pwa.install(), 'unavailable');
  stop();
  handlers.beforeinstallprompt(fakePrompt('dismissed'));
  assert.deepEqual(seen, [false, true, false]);
});

test('dismissed choice and appinstalled', async () => {
  handlers.beforeinstallprompt(fakePrompt('dismissed'));
  assert.equal(await S2Pwa.install(), 'dismissed');
  handlers.beforeinstallprompt(fakePrompt('accepted'));
  handlers.appinstalled();
  assert.equal(S2Pwa.canInstall(), false);
});

test('isStandalone reads display mode and iOS standalone', () => {
  assert.equal(S2Pwa.isStandalone(), false);
  window.matchMedia = () => ({ matches: true });
  assert.equal(S2Pwa.isStandalone(), true);
});
