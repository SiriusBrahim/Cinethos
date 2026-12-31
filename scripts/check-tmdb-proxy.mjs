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
  const startedAt = Date.now();
  try {
    const res = await fetch(url, { redirect: 'manual', signal: AbortSignal.timeout(15_000) });
    const body = await res.text();
    return { res, body, url, durationMs: Date.now() - startedAt };
  } catch (error) {
    return { res: null, body: '', url, durationMs: Date.now() - startedAt, error };
  }
}

async function getImage(pathAndQuery) {
  const url = `${baseUrl}${pathAndQuery}`;
  const startedAt = Date.now();
  try {
    const res = await fetch(url, { redirect: 'manual', signal: AbortSignal.timeout(15_000) });
    const bytes = new Uint8Array(await res.arrayBuffer());
    return {
      res,
      bytes,
      contentType: res.headers.get('content-type') || '',
      url,
      durationMs: Date.now() - startedAt,
    };
  } catch (error) {
    return { res: null, bytes: new Uint8Array(0), contentType: '', url, durationMs: Date.now() - startedAt, error };
  }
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

function hasResults(json) {
  return Array.isArray(json?.results) && json.results.length > 0;
}

function formatTiming(result) {
  if (!result.res) return `istek hatası: ${result.error?.message || result.error}`;
  return `HTTP ${result.res.status}, ${result.durationMs} ms`;
}

async function main() {
  // 1. Durum ucu: yapılandırma ve kaynak.
  const status = await get('/api/tmdb-status');
  const statusJson = parseJson(status.body);
  if (!status.res) {
    fail('status', formatTiming(status));
  } else if (status.res.status !== 200 || !statusJson) {
    fail('status', `${formatTiming(status)}, JSON gövde yok`);
  } else if (statusJson.configured !== true) {
    fail('status', `${formatTiming(status)}, configured=false — sunucuda TMDB_API_KEY yok`);
  } else if (statusJson.source !== 'live') {
    fail('status', `${formatTiming(status)}, source=${statusJson.source} — canlı değil`);
  } else {
    pass('status', `${formatTiming(status)}, configured=true, source=live`);
  }

  // 2. Canlı uçlar: keşif, filtre, arama, sayfalama, detay, sezon/bölüm.
  const cases = [
    {
      name: 'discover/movie',
      path: '/api/tmdb?path=%2Fdiscover%2Fmovie&language=tr-TR&page=1',
      expect: hasResults,
      detail: 'popüler film listesi',
    },
    {
      name: 'discover/tv',
      path: '/api/tmdb?path=%2Fdiscover%2Ftv&language=tr-TR&page=1',
      expect: hasResults,
      detail: 'popüler dizi listesi',
    },
    {
      name: 'discover/movie filtre',
      path: '/api/tmdb?path=%2Fdiscover%2Fmovie&language=tr-TR&page=1&with_genres=878&primary_release_date.gte=2010-01-01&primary_release_date.lte=2010-12-31&vote_average.gte=8',
      expect: (json) =>
        hasResults(json) &&
        json.results.every(
          (item) =>
            String(item.release_date || '').startsWith('2010-') &&
            Number(item.vote_average || 0) >= 8
        ),
      detail: 'tür + yıl + puan filtreleri',
    },
    {
      name: 'discover/tv filtre',
      path: '/api/tmdb?path=%2Fdiscover%2Ftv&language=tr-TR&page=1&with_genres=18&first_air_date.gte=2011-01-01&first_air_date.lte=2011-12-31&vote_average.gte=8',
      expect: (json) =>
        hasResults(json) &&
        json.results.every(
          (item) =>
            String(item.first_air_date || '').startsWith('2011-') &&
            Number(item.vote_average || 0) >= 8
        ),
      detail: 'dizi tür + yayın yılı + puan filtreleri',
    },
    {
      name: 'search/multi',
      path: '/api/tmdb?path=%2Fsearch%2Fmulti&query=matrix&language=tr-TR',
      expect: hasResults,
      detail: 'film/dizi araması',
    },
    {
      name: 'search/multi sayfa 2',
      path: '/api/tmdb?path=%2Fsearch%2Fmulti&query=the&language=tr-TR&page=2',
      expect: (json) => json?.page === 2 && hasResults(json),
      detail: 'sayfalama',
    },
    {
      name: 'movie/550',
      path: '/api/tmdb?path=%2Fmovie%2F550&language=tr-TR&append_to_response=credits',
      expect: (json) =>
        typeof json?.id === 'number' &&
        typeof json.title === 'string' &&
        Array.isArray(json.credits?.cast) &&
        json.credits.cast.length > 0 &&
        Array.isArray(json.credits?.crew) &&
        json.credits.crew.some((member) => String(member.job || '').toLowerCase() === 'director') &&
        typeof json.poster_path === 'string' &&
        typeof json.backdrop_path === 'string',
      detail: 'film detayı, oyuncu, yönetmen, poster ve arka plan yolu',
    },
    {
      name: 'tv/1399',
      path: '/api/tmdb?path=%2Ftv%2F1399&language=tr-TR&append_to_response=credits',
      expect: (json) =>
        typeof json?.id === 'number' &&
        typeof json.name === 'string' &&
        Array.isArray(json.credits?.cast) &&
        json.credits.cast.length > 0 &&
        Array.isArray(json.created_by) &&
        json.created_by.length > 0 &&
        Array.isArray(json.seasons) &&
        json.seasons.length > 0 &&
        typeof json.poster_path === 'string' &&
        typeof json.backdrop_path === 'string',
      detail: 'dizi detayı, oyuncu, yaratıcı, sezon listesi ve görsel yolları',
    },
    {
      name: 'tv/1399/season/1',
      path: '/api/tmdb?path=%2Ftv%2F1399%2Fseason%2F1&language=tr-TR',
      expect: (json) =>
        Array.isArray(json?.episodes) &&
        json.episodes.length > 0 &&
        json.episodes.every(
          (episode) =>
            typeof episode.episode_number === 'number' &&
            typeof episode.name === 'string' &&
            episode.name.length > 0
        ) &&
        json.episodes.some((episode) => typeof episode.still_path === 'string'),
      detail: 'sezon ve bölüm listesi',
    },
  ];

  for (const testCase of cases) {
    const result = await get(testCase.path);
    if (!result.res) {
      fail(testCase.name, formatTiming(result));
      continue;
    }
    if (result.res.status !== 200) {
      fail(testCase.name, formatTiming(result));
      continue;
    }
    if (source(result.res) !== 'live') {
      fail(testCase.name, `${formatTiming(result)}, X-CineTrack-Source=${source(result.res) || 'yok'} — canlı değil`);
      continue;
    }
    const json = parseJson(result.body);
    if (!json || json._source === 'demo') {
      fail(testCase.name, `${formatTiming(result)}, demo veya geçersiz gövde`);
      continue;
    }
    if (!testCase.expect(json)) {
      fail(testCase.name, `${formatTiming(result)}, beklenen veri yapısı yok veya sonuç boş (${testCase.detail})`);
      continue;
    }
    pass(testCase.name, `${formatTiming(result)}, ${testCase.detail}`);
    checkNoCredentialLeak(`${testCase.name} kimlik`, result.res, result.body);
  }

  // 3. Görsel proxy: poster gerçek bir raster görsel olarak döner.
  const imagePath = '/api/tmdb-image?path=%2FgEU2QniE6E77NI6lCU6MxlNBvIx.jpg&size=w500';
  const image = await getImage(imagePath);
  if (!image.res) {
    fail('görsel (poster)', formatTiming(image));
  } else if (image.res.status !== 200) {
    fail('görsel (poster)', formatTiming(image));
  } else if (!/^image\/(?:jpeg|png|webp|gif|avif)/i.test(image.contentType) || image.bytes.length === 0) {
    fail('görsel (poster)', `${formatTiming(image)}, content-type=${image.contentType || 'yok'}, bayt=${image.bytes.length}`);
  } else {
    pass('görsel (poster)', `${formatTiming(image)}, ${image.contentType}, ${image.bytes.length} bayt`);
  }

  // 4. Negatif sözleşme testleri.
  const negatives = [
    { name: 'geçersiz path', path: '/api/tmdb?path=%2Faccount', expect: 400 },
    { name: 'istemci api_key', path: '/api/tmdb?path=%2Fdiscover%2Fmovie&api_key=stolen', expect: 400 },
    { name: 'bilinmeyen parametre', path: '/api/tmdb?path=%2Fdiscover%2Fmovie&foo=bar', expect: 400 },
  ];

  for (const testCase of negatives) {
    const result = await get(testCase.path);
    if (!result.res) {
      fail(testCase.name, formatTiming(result));
    } else if (result.res.status === testCase.expect) {
      pass(testCase.name, `${formatTiming(result)}, beklenen HTTP ${testCase.expect}`);
    } else {
      fail(testCase.name, `${formatTiming(result)}, beklenen HTTP ${testCase.expect}`);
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
