#!/usr/bin/env node
/**
 * P1-8 / A1 — canlı TMDB proxy sözleşme kontrolü.
 *
 * Kullanım:
 *   node scripts/check-tmdb-proxy.mjs https://<proxy-kökü>
 *   TMDB_PROXY_BASE_URL=https://<proxy-kökü> node scripts/check-tmdb-proxy.mjs
 *
 * Çıkış kodları:
 *   0 = canlı proxy doğrulandı
 *   1 = doğrulama başarısız (proxy canlı değil, sözleşme bozuk veya kimlik sızıntısı)
 *   2 = ATLANDI / YAPILANDIRILMADI (adres yok)
 *
 * Bu betik anahtar istemez ve anahtar yazmaz. HTTP 200 tek başına başarı
 * değildir: `source=live` ve gerçek TMDB gövdesi zorunludur. Demo yanıtı
 * başarı sayılmaz.
 */

const baseUrl = (process.argv[2] || process.env.TMDB_PROXY_BASE_URL || '').trim().replace(/\/+$/, '');

if (!baseUrl) {
  console.log('SKIPPED / NOT CONFIGURED: TMDB_PROXY_BASE_URL yok. Canlı doğrulama yapılmadı.');
  process.exit(2);
}

const failures = [];
const passes = [];

function pass(name, detail = '') {
  passes.push(name);
  console.log(`PASS ${name}${detail ? ` — ${detail}` : ''}`);
}

function fail(name, detail) {
  failures.push(`${name}: ${detail}`);
  console.log(`FAIL ${name} — ${detail}`);
}

async function get(pathAndQuery) {
  const url = `${baseUrl}${pathAndQuery}`;
  const res = await fetch(url, { redirect: 'manual' });
  const body = await res.text();
  return { res, body, url };
}

function source(res) {
  return (res.headers.get('x-cinetrack-source') || '').toLowerCase();
}

function parseJson(body) {
  try {
    return JSON.parse(body);
  } catch {
    return null;
  }
}

function checkNoCredentialLeak(name, res, body) {
  const headerText = [...res.headers.entries()].map(([k, v]) => `${k}: ${v}`).join('\n');
  if (/\bapi_key\b/i.test(headerText) || /^authorization:/im.test(headerText)) {
    fail(name, 'yanıt başlığında kimlik alanı var');
    return;
  }
  if (/"api_key"\s*:/i.test(body)) {
    fail(name, 'yanıt gövdesinde api_key alanı var');
    return;
  }
  if (/"status_code"\s*:\s*7/.test(body)) {
    fail(name, 'TMDB anahtarı geçersiz (status_code 7)');
    return;
  }
  pass(name, 'kimlik sızıntısı yok');
}

async function main() {
  // 1. Durum ucu: yapılandırma ve kaynak.
  const status = await get('/api/tmdb-status');
  const statusJson = parseJson(status.body);
  if (status.res.status !== 200 || !statusJson) {
    fail('status', `HTTP ${status.res.status}, JSON gövde yok`);
  } else if (statusJson.configured !== true) {
    fail('status', 'configured=false — sunucuda TMDB_API_KEY yok');
  } else if (statusJson.source !== 'live') {
    fail('status', `source=${statusJson.source} — canlı değil`);
  } else {
    pass('status', 'configured=true, source=live');
  }

  // 2. Canlı uçlar: film, dizi, arama, detay.
  const cases = [
    {
      name: 'discover/movie',
      path: '/api/tmdb?path=%2Fdiscover%2Fmovie&language=tr-TR&page=1',
      expect: (json) => Array.isArray(json.results) && json.results.length > 0,
    },
    {
      name: 'discover/tv',
      path: '/api/tmdb?path=%2Fdiscover%2Ftv&language=tr-TR&page=1',
      expect: (json) => Array.isArray(json.results) && json.results.length > 0,
    },
    {
      name: 'search/multi',
      path: '/api/tmdb?path=%2Fsearch%2Fmulti&query=matrix&language=tr-TR',
      expect: (json) => Array.isArray(json.results) && json.results.length > 0,
    },
    {
      name: 'movie/550',
      path: '/api/tmdb?path=%2Fmovie%2F550&language=tr-TR',
      expect: (json) => typeof json.id === 'number' && typeof json.title === 'string',
    },
  ];

  for (const testCase of cases) {
    const { res, body } = await get(testCase.path);
    const json = parseJson(body);
    if (res.status !== 200) {
      fail(testCase.name, `HTTP ${res.status}`);
      continue;
    }
    if (source(res) !== 'live') {
      fail(testCase.name, `X-CineTrack-Source=${source(res) || 'yok'} — canlı değil`);
      continue;
    }
    if (!json || json._source === 'demo') {
      fail(testCase.name, 'demo veya geçersiz gövde');
      continue;
    }
    if (!testCase.expect(json)) {
      fail(testCase.name, 'beklenen JSON yapısı yok veya sonuç boş');
      continue;
    }
    checkNoCredentialLeak(testCase.name, res, body);
  }

  // 3. Negatif sözleşme testleri.
  const negatives = [
    { name: 'geçersiz path', path: '/api/tmdb?path=%2Faccount', expect: 400 },
    { name: 'istemci api_key', path: '/api/tmdb?path=%2Fdiscover%2Fmovie&api_key=stolen', expect: 400 },
    { name: 'bilinmeyen parametre', path: '/api/tmdb?path=%2Fdiscover%2Fmovie&foo=bar', expect: 400 },
  ];

  for (const testCase of negatives) {
    const { res } = await get(testCase.path);
    if (res.status === testCase.expect) {
      pass(testCase.name, `HTTP ${res.status}`);
    } else {
      fail(testCase.name, `HTTP ${res.status}, beklenen ${testCase.expect}`);
    }
  }

  console.log(`\n${passes.length} geçti, ${failures.length} başarısız.`);
  if (failures.length) {
    for (const failure of failures) console.log(`  - ${failure}`);
    console.log('SONUÇ: CANLI BAĞLANTI DOĞRULANMADI.');
    process.exit(1);
  }
  console.log('SONUÇ: CANLI BAĞLANTI DOĞRULANDI (source=live, gerçek TMDB gövdeleri).');
}

main().catch((error) => {
  console.error(`FAIL istek hatası — ${error?.message || error}`);
  process.exit(1);
});
