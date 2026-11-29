import test from 'node:test';
import assert from 'node:assert/strict';

import {
  API_ORIGIN_STORAGE_KEY,
  normalizeApiOrigin,
  readStoredApiOrigin,
  resolveApiOriginFrom,
  storeApiOrigin,
} from '../src/app/api-origin.ts';

function memoryStorage(initial = {}) {
  const map = new Map(Object.entries(initial));
  return {
    map,
    getItem: (key) => (map.has(key) ? map.get(key) : null),
    setItem: (key, value) => map.set(key, String(value)),
    removeItem: (key) => map.delete(key),
  };
}

test('origin: yalnızca https (ve yerel geliştirme) kabul edilir', () => {
  assert.equal(normalizeApiOrigin('https://cinethos.example/'), 'https://cinethos.example');
  assert.equal(normalizeApiOrigin('http://localhost:3000'), 'http://localhost:3000');
  assert.equal(normalizeApiOrigin('http://127.0.0.1:3000'), 'http://127.0.0.1:3000');
  assert.equal(normalizeApiOrigin('http://cinethos.example'), '', 'uzak http reddedilir');
  assert.equal(normalizeApiOrigin('javascript:alert(1)'), '');
  assert.equal(normalizeApiOrigin('ftp://cinethos.example'), '');
});

test('origin: kimlik bilgisi, yol ve sorgu taşıyan adresler reddedilir', () => {
  assert.equal(normalizeApiOrigin('https://kullanici:sifre@cinethos.example'), '');
  assert.equal(normalizeApiOrigin('https://cinethos.example/api'), '');
  assert.equal(normalizeApiOrigin('https://cinethos.example/?x=1'), '');
  assert.equal(normalizeApiOrigin('   '), '');
  assert.equal(normalizeApiOrigin(null), '');
});

test('origin: cihazda saklama, okuma ve temizleme', () => {
  const storage = memoryStorage();
  const saved = storeApiOrigin(storage, 'https://cinethos.example/');
  assert.equal(saved.ok, true);
  assert.equal(saved.origin, 'https://cinethos.example');
  assert.equal(storage.getItem(API_ORIGIN_STORAGE_KEY), 'https://cinethos.example');
  assert.equal(readStoredApiOrigin(storage), 'https://cinethos.example');

  const invalid = storeApiOrigin(storage, 'http://uzak.example');
  assert.equal(invalid.ok, false);
  assert.match(invalid.error, /https/);
  assert.equal(readStoredApiOrigin(storage), 'https://cinethos.example', 'geçersiz değer yazılmaz');

  const cleared = storeApiOrigin(storage, '');
  assert.equal(cleared.ok, true);
  assert.equal(readStoredApiOrigin(storage), '');
});

test('origin: öncelik dağıtım → cihaz → derleme değişkeni', () => {
  assert.equal(
    resolveApiOriginFrom({
      runtime: 'https://runtime.example',
      stored: 'https://stored.example',
      env: 'https://env.example',
    }),
    'https://runtime.example'
  );
  assert.equal(
    resolveApiOriginFrom({ runtime: '', stored: 'https://stored.example', env: 'https://env.example' }),
    'https://stored.example'
  );
  assert.equal(resolveApiOriginFrom({ env: 'https://env.example' }), 'https://env.example');
  assert.equal(resolveApiOriginFrom({}), '', 'hiçbir kaynak yoksa göreli istekler kullanılır');
  assert.equal(
    resolveApiOriginFrom({ runtime: 'javascript:alert(1)', stored: 'gecersiz', env: 'https://env.example' }),
    'https://env.example',
    'geçersiz kaynaklar sessizce atlanır'
  );
});

test('origin: depo erişilemezse çökmez', () => {
  const throwing = {
    getItem() {
      throw new Error('kapalı');
    },
    setItem() {
      throw new Error('kapalı');
    },
    removeItem() {
      throw new Error('kapalı');
    },
  };
  assert.equal(readStoredApiOrigin(throwing), '');
  assert.equal(storeApiOrigin(throwing, 'https://cinethos.example').ok, false);
});
