/**
 * Faz 0 — HTML referans parity fixture üreticisi.
 *
 * Amaç: Android Native parity testlerinde kullanılacak beklenen çıktıları
 * TAHMİN ederek değil, HTML kaynak fonksiyonlarını ÇALIŞTIRARAK üretmek.
 *
 * Kullanım:
 *   node_modules/.bin/tsx scripts/generate-parity-fixtures.ts
 *
 * Çıktı: android/app/src/test/resources/parity/*.json
 *
 * Her fixture dosyası şunları taşır:
 *   - fixtureId, title
 *   - sourceFiles / sourceFunctions: beklenen değeri üreten gerçek HTML kodu
 *   - input: anonim, sabit zaman damgalı girdi
 *   - expected: yukarıdaki fonksiyonların bu girdiyle ürettiği gerçek çıktı
 *
 * Bir fixture üretilemezse dosya yazılmaz; manifest'te status=error ve hata
 * mesajı kaydedilir. Hiçbir fixture elle yazılmış beklenen değer içermez.
 */

import { mkdirSync, writeFileSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';

import { Stats } from '../src/components/Stats.tsx';
import {
  scoreRecommendationPool,
  selectRecommendationBatch,
} from '../src/modules/recommendations/pipeline.ts';

// Uygulama katmanı adaptörleri: encoding portunu kaydeder. İlişki grafiği ve
// zevk haritası bu port olmadan hesaplanmaz (HTML testleri de aynı importu yapar).
import '../src/services/core-adapters.ts';

import {
  normalizeSavedItem,
  normalizeFavoriteActors,
} from '../src/core/media/document-normalize.ts';
import { parseBackupText } from '../src/core/media/backup-parse.ts';
import {
  makeMediaKey,
  parseMediaKey,
  canonicalizeMediaKey,
  canonicalizeMediaKeyList,
  RECOMMENDATION_WEIGHTS_V3,
  bayesianRating,
  actorFrequency,
  pairMatchScore,
  castHarmonyScore,
  calculateGenreSim,
  calculateStorySim,
  calculateCastSim,
  calculateAtmosphereSim,
  calculateEraSim,
  computeLovedSimilarityScore,
  buildTasteProfileV3,
  resolveMediaType,
} from '../src/core/cinetrack-core.ts';
import {
  resolveEffectiveItemState,
  filterRecommendableItems,
  collectEffectiveStateConflicts,
} from '../src/core/item-effective-state.ts';
import {
  reconcileUserDataDocumentsLossless,
  mergeSavedItemListsLossless,
} from '../src/core/user-data-merge.ts';
import {
  setEpisodeWatched,
  setSeasonWatchedCount,
  mergeSeasonProgressLossless,
  contiguousWatchedCount,
} from '../src/core/season-progress.ts';
import {
  normalizeWorkTitle,
  extractSeriesPartInfo,
  areDistinctSeriesParts,
  detectDuplicateSavedItems,
} from '../src/core/duplicate-detector.ts';
import { createClientLibraryService } from '../src/modules/library/client-service.ts';
import { computeSingleMediaProfile } from '../src/core/taste/profile-aggregator.ts';
import { extractContentTasteItem } from '../src/core/taste/feature-extractor.ts';
import {
  precomputeRelationshipContent,
  buildRelationshipGraph,
} from '../src/core/relationship-explorer.ts';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(HERE, '..');
const OUT_DIR = path.join(ROOT, 'android', 'app', 'src', 'test', 'resources', 'parity');

const HTML_REF = '051a746068169f27ffad69e705b6c6e2ab81c59e';
const NOW = '2026-12-05T09:00:00.000Z';
const T1 = '2026-01-01T10:00:00.000Z';
const T2 = '2026-02-01T10:00:00.000Z';
const T3 = '2026-03-01T10:00:00.000Z';
// Tombstone normalizasyonu 30 günden eski damgaları düşürür; bu yüzden
// 30 günlük pencere içinde kalan sabit bir damga kullanılır.
const RECENT_TOMBSTONE = '2026-11-20T10:00:00.000Z';
const AFTER_TOMBSTONE = '2026-11-25T10:00:00.000Z';

const round = (value: number, digits = 4): number =>
  Number.isFinite(value) ? Number(value.toFixed(digits)) : value;

function item(id: number | string, mediaType: 'movie' | 'tv', overrides: Record<string, any> = {}) {
  const normalized = normalizeSavedItem({
    id,
    media_type: mediaType,
    title: `Fixture ${mediaType} ${id}`,
    status: 'watchlist',
    personal_rating: '',
    addedAt: T1,
    updatedAt: T1,
    ...overrides,
  });
  if (!normalized) throw new Error(`normalizeSavedItem null döndü: ${mediaType}:${id}`);
  return normalized;
}

function emptyPrefs(overrides: Record<string, any> = {}) {
  return {
    disliked: [] as string[],
    hidden: [] as string[],
    providers: [] as string[],
    mood: '',
    reminders: false,
    notified: [] as string[],
    ...overrides,
  };
}

function backupPayload(version: number, items: any[], extra: Record<string, any> = {}) {
  return { version, items, ...extra };
}

const results: Array<Record<string, any>> = [];

function defineFixture(
  fixtureId: string,
  title: string,
  sourceFiles: string[],
  sourceFunctions: string[],
  notes: string,
  build: () => { input: any; expected: any }
) {
  try {
    const { input, expected } = build();
    const payload = {
      fixtureId,
      title,
      htmlRef: HTML_REF,
      generatedBy: 'scripts/generate-parity-fixtures.ts',
      sourceFiles,
      sourceFunctions,
      notes,
      input,
      expected,
    };
    const file = `${fixtureId.toLowerCase()}.json`;
    writeFileSync(path.join(OUT_DIR, file), `${JSON.stringify(payload, null, 2)}\n`, 'utf8');
    results.push({ fixtureId, title, status: 'ok', file, sourceFunctions });
    console.log(`[ok]   ${fixtureId} -> ${file}`);
  } catch (error) {
    const message = error instanceof Error ? `${error.name}: ${error.message}` : String(error);
    results.push({ fixtureId, title, status: 'error', error: message, sourceFunctions });
    console.error(`[FAIL] ${fixtureId}: ${message}`);
  }
}

mkdirSync(OUT_DIR, { recursive: true });

// ---------------------------------------------------------------------------
// P-001 — Kütüphane kayıtları ve etkin durum çözümü
// ---------------------------------------------------------------------------
defineFixture(
  'P-001',
  'Kütüphane kayıtları + hidden/disliked etkin durum çözümü',
  ['src/core/item-effective-state.ts', 'src/core/keys.ts', 'src/core/media/document-normalize.ts'],
  [
    'normalizeSavedItem',
    'makeMediaKey',
    'resolveEffectiveItemState',
    'filterRecommendableItems',
    'collectEffectiveStateConflicts',
  ],
  'Öncelik: disliked > hidden > saved > available. Gizli/ilgilenilmeyen içerik kütüphanede kalır, öneriden çıkar.',
  () => {
    const items = [
      item(27205, 'movie', { title: 'Fixture Inception', status: 'completed', personal_rating: 9, ratedAt: T1, completedAt: T1 }),
      item(1396, 'tv', { title: 'Fixture Breaking Bad', status: 'watching', watchedAt: T2 }),
      item(603, 'movie', { title: 'Fixture Matrix', status: 'watchlist' }),
      item(680, 'movie', { title: 'Fixture Pulp Fiction', status: 'completed', personal_rating: 8 }),
      item(1399, 'tv', { title: 'Fixture Game of Thrones', status: 'watchlist' }),
    ];
    const preferences = emptyPrefs({
      hidden: ['movie:680'],
      disliked: ['movie:680', 'tv:1399'],
    });
    const profile = { items, preferences };
    const probeKeys = ['movie:27205', 'tv:1396', 'movie:603', 'movie:680', 'tv:1399', 'movie:999999'];
    // resolveEffectiveItemState girdi sözleşmesi `savedItems` alanını okur (profil
    // modelindeki `items` alanı değil); ikisi arasındaki eşleme burada açıkça yapılır.
    const effectiveInput = { savedItems: items, preferences };
    const candidates = [
      { id: 27205, media_type: 'movie', title: 'Fixture Inception' },
      { id: 680, media_type: 'movie', title: 'Fixture Pulp Fiction' },
      { id: 1399, media_type: 'tv', title: 'Fixture Game of Thrones' },
      { id: 550, media_type: 'movie', title: 'Fixture Fight Club' },
    ];
    return {
      input: { profile, probeKeys, candidates },
      expected: {
        items: items.map((entry) => ({
          mediaKey: makeMediaKey(entry),
          status: entry.status,
          personal_rating: entry.personal_rating,
        })),
        states: probeKeys.map((key) => {
          const parsed = parseMediaKey(key);
          return {
            mediaKey: key,
            ...resolveEffectiveItemState(
              effectiveInput,
              parsed ? { id: Number(parsed.id), media_type: parsed.type } : null
            ),
          };
        }),
        recommendationPool: filterRecommendableItems(profile, candidates).map((entry) => ({
          id: entry.id,
          media_type: entry.media_type,
        })),
        recommendationPoolExcludingSaved: filterRecommendableItems(profile, candidates, { excludeSaved: true }).map(
          (entry) => ({ id: entry.id, media_type: entry.media_type })
        ),
        conflicts: collectEffectiveStateConflicts(profile),
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-002 — Media key: aynı numeric ID, film ve dizi ayrımı
// ---------------------------------------------------------------------------
defineFixture(
  'P-002',
  'Media key üretimi/ayrıştırma: aynı ID film ve dizi',
  ['src/core/keys.ts'],
  ['makeMediaKey', 'parseMediaKey', 'canonicalizeMediaKey', 'canonicalizeMediaKeyList'],
  'Film ve dizi aynı numeric ID kullandığında anahtarlar birbirini etkilememeli; eski tire biçimi kanonikleşir.',
  () => {
    return {
      input: {
        objectKeys: [
          { id: 550, media_type: 'movie' },
          { id: 550, media_type: 'tv' },
          { id: 'custom-dune-2021', media_type: 'movie' },
          { id: 550 },
          { mediaKey: 'tv:550', id: 550 },
          { mediaKey: 'movie-550', id: 550 },
        ],
        explicitKeys: [['movie', 550], ['tv', '550'], ['unknown', 550]],
        list: ['movie-550', 'movie:550', 'tv:550', 'bad', 'movie-550'],
      },
      expected: {
        madeFromObjects: [
          { id: 550, media_type: 'movie' },
          { id: 550, media_type: 'tv' },
          { id: 'custom-dune-2021', media_type: 'movie' },
          { id: 550 },
        ].map((entry) => makeMediaKey(entry)),
        madeExplicit: [
          ['movie', 550],
          ['tv', '550'],
          ['unknown', 550],
        ].map(([type, id]) => makeMediaKey(type as any, id)),
        parsed: ['movie:550', 'tv:550', 'tv-550', 'bad'].map((key) => ({ key, parsed: parseMediaKey(key) })),
        canonicalized: ['movie-550', 'tv-550', 'movie:550', 'bad', '  movie:12  '].map((key) => ({
          key,
          canonical: canonicalizeMediaKey(key),
        })),
        canonicalList: canonicalizeMediaKeyList(['movie-550', 'movie:550', 'tv:550', 'bad', 'movie-550']),
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-003 — Hidden / disliked yazma davranışı (A2 referansı)
// ---------------------------------------------------------------------------
defineFixture(
  'P-003',
  'A2 referansı: kaydetme/durum değiştirme hidden ve disliked tercihini temizlemez',
  [
    'src/modules/library/client-service.ts',
    'src/core/item-effective-state.ts',
    'src/core/keys.ts',
  ],
  [
    'ClientLibraryService.saveItem',
    'ClientLibraryService.setItemStatus',
    'ClientLibraryService.rateItem',
    'ClientLibraryService.removeItem',
    'resolveEffectiveItemState',
  ],
  'Aynı profil üzerinde hidden+disliked işaretli içerik kaydedilir, durumu değiştirilir, puanlanır; tercihler korunur. Kayıt silinince tombstone yazılır, tercihe dokunulmaz.',
  () => {
    const preferences = emptyPrefs({
      hidden: ['movie:680'],
      disliked: ['tv:1399'],
    });
    let savedItems = [
      item(680, 'movie', { title: 'Fixture Pulp Fiction', status: 'watchlist' }),
      item(1399, 'tv', { title: 'Fixture Game of Thrones', status: 'watchlist' }),
    ];
    const tombstones: Record<string, string> = {};
    const service = createClientLibraryService({
      getSavedItems: () => savedItems,
      applySavedItem: (normalized) => {
        savedItems = [
          ...savedItems.filter((entry) => makeMediaKey(entry) !== makeMediaKey(normalized)),
          normalized,
        ];
      },
      applySavedItems: (items) => {
        savedItems = items;
      },
      applyTombstone: (mediaKey, deletedAtIso) => {
        tombstones[mediaKey] = deletedAtIso;
      },
      now: () => NOW,
    });

    const savedHidden = service.saveItem(
      { id: 680, media_type: 'movie', title: 'Fixture Pulp Fiction', genre_ids: [18, 80] },
      'completed',
      9,
      { addedAt: T1 }
    );
    const statusDisliked = service.setItemStatus(
      { id: 1399, media_type: 'tv', title: 'Fixture Game of Thrones' },
      'watching'
    );
    const ratedHidden = service.rateItem(
      { id: 680, media_type: 'movie', title: 'Fixture Pulp Fiction' },
      10
    );
    const removed = service.removeItem({ id: 680, media_type: 'movie', title: 'Fixture Pulp Fiction' });

    return {
      input: { initialPreferences: preferences, initialSavedKeys: ['movie:680', 'tv:1399'], now: NOW },
      expected: {
        preferencesAfterOperations: preferences,
        savedAfterOperations: savedItems.map((entry) => ({
          mediaKey: makeMediaKey(entry),
          status: entry.status,
          personal_rating: entry.personal_rating,
        })),
        saveResult: savedHidden
          ? { mediaKey: makeMediaKey(savedHidden), status: savedHidden.status, rating: savedHidden.personal_rating }
          : null,
        setStatusResult: statusDisliked
          ? { mediaKey: makeMediaKey(statusDisliked), status: statusDisliked.status }
          : null,
        rateResult: ratedHidden
          ? { mediaKey: makeMediaKey(ratedHidden), status: ratedHidden.status, rating: ratedHidden.personal_rating }
          : null,
        removedKey: removed ? makeMediaKey(removed) : null,
        tombstones,
        effectiveStateAfter: {
          hiddenContent: resolveEffectiveItemState({ savedItems, preferences }, { id: 680, media_type: 'movie' }),
          dislikedContent: resolveEffectiveItemState({ savedItems, preferences }, { id: 1399, media_type: 'tv' }),
        },
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-004 — Tombstone: silme, yeniden ekleme, iki yönlü merge
// ---------------------------------------------------------------------------
defineFixture(
  'P-004',
  'Tombstone yaşam döngüsü: silinen kayıt merge ile geri gelmez, bilinçli yeniden ekleme kazanır',
  ['src/core/user-data-merge.ts', 'src/core/media/document-normalize.ts', 'src/core/item-dates.ts'],
  ['normalizeSavedItem', 'reconcileUserDataDocumentsLossless'],
  'Silme tombstone yazar; eşzamanlı birleştirmede tombstone daha yeniyse kayıt dönmez. Kayıt tombstone’dan daha yeni bir etkileşim taşıyorsa geri gelir.',
  () => {
    const deletedItem = item(680, 'movie', {
      title: 'Fixture Pulp Fiction',
      status: 'completed',
      personal_rating: 9,
      ratedAt: T1,
      completedAt: T1,
      updatedAt: T1,
    });
    const baseDoc = (overrides: Record<string, any>) => ({
      version: 3,
      schemaVersion: 4,
      activeProfileId: 'profile-a',
      revision: 7,
      updatedAt: T1,
      profiles: [
        {
          id: 'profile-a',
          name: 'Fixture A',
          createdAt: T1,
          preferences: emptyPrefs(),
          items: [],
          favoriteActors: [],
          ...overrides,
        },
      ],
    });

    const localDoc = baseDoc({ items: [deletedItem] });
    const remoteDoc = baseDoc({ deleted_keys: { 'movie:680': RECENT_TOMBSTONE } });
    const tombstoneWins = reconcileUserDataDocumentsLossless(localDoc, remoteDoc);

    // Kayıt, tombstone'dan daha yeni bir tamamlanma taşıyor → kayıt kazanır.
    const newerItem = item(680, 'movie', {
      title: 'Fixture Pulp Fiction',
      status: 'completed',
      personal_rating: 9,
      completedAt: AFTER_TOMBSTONE,
      updatedAt: AFTER_TOMBSTONE,
    });
    const localDocNewer = baseDoc({ items: [newerItem] });
    const reAddWins = reconcileUserDataDocumentsLossless(localDocNewer, remoteDoc);

    const summary = (result: ReturnType<typeof reconcileUserDataDocumentsLossless>) => ({
      itemKeys: (result.mergedDoc.profiles[0]?.items || []).map((entry) => makeMediaKey(entry)),
      deletedKeys: result.mergedDoc.profiles[0]?.deleted_keys || {},
      addedToLocal: result.addedToLocal,
      addedToRemote: result.addedToRemote,
      updatedItems: result.updatedItems,
      conflictCount: result.conflicts.length,
    });

    return {
      input: {
        tombstoneIso: RECENT_TOMBSTONE,
        localItem: { mediaKey: 'movie:680', status: deletedItem.status, completedAt: deletedItem.completedAt },
        remoteDeletedKeys: { 'movie:680': RECENT_TOMBSTONE },
        reAddedItem: { mediaKey: 'movie:680', completedAt: AFTER_TOMBSTONE },
      },
      expected: {
        tombstoneWins: summary(tombstoneWins),
        reAddWins: summary(reAddWins),
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-005 — Duplicate tespiti
// ---------------------------------------------------------------------------
defineFixture(
  'P-005',
  'Yinelenen kayıt tespiti: aynı başlık/farklı yıl, seri parçaları, film-dizi ayrımı',
  ['src/core/duplicate-detector.ts', 'src/core/encoding.ts'],
  [
    'normalizeWorkTitle',
    'extractSeriesPartInfo',
    'areDistinctSeriesParts',
    'detectDuplicateSavedItems',
  ],
  'Başlık normalizasyonu, seri parçası ayrımı ve çift kayıt adayları gerçek HTML fonksiyonlarıyla üretilir; birleştirme kullanıcı onayına bağlıdır.',
  () => {
    const titles = [
      'The Godfather',
      'The Godfather Part II',
      'The Godfather Part III',
      'Dune',
      'Dune: Part Two',
      'Blade Runner',
      'Blade Runner 2049',
    ];
    const items = [
      item(238, 'movie', { title: 'The Godfather', status: 'completed', personal_rating: 10, overview: 'Mafia family saga crime drama', genre_ids: [18, 80] }),
      item(240, 'movie', { title: 'The Godfather Part II', status: 'completed', personal_rating: 9, overview: 'Mafia family saga crime drama prequel', genre_ids: [18, 80] }),
      item(242, 'movie', { title: 'The Godfather Part III', status: 'watchlist' }),
      item(438631, 'movie', { title: 'Dune', status: 'completed', personal_rating: 8, overview: 'desert planet spice empire science fiction', genre_ids: [878, 12] }),
      item(693134, 'movie', { title: 'Dune: Part Two', status: 'watchlist', overview: 'desert planet spice empire science fiction', genre_ids: [878, 12] }),
      item(78, 'movie', { title: 'Blade Runner', status: 'completed', personal_rating: 9, overview: 'replicant detective rain neon city', genre_ids: [878, 53] }),
      item(335984, 'movie', { title: 'Blade Runner 2049', status: 'watchlist', overview: 'replicant detective rain neon city', genre_ids: [878, 53] }),
      item(95396, 'tv', { title: 'Blade Runner', status: 'watchlist' }),
    ];
    return {
      input: {
        titles,
        distinctPairs: [
          ['The Godfather', 'The Godfather Part II'],
          ['The Godfather Part II', 'The Godfather Part III'],
          ['Dune', 'Dune: Part Two'],
          ['Blade Runner', 'Blade Runner 2049'],
          ['Blade Runner', 'Blade Runner 2049'],
        ],
        items: items.map((entry) => ({ mediaKey: makeMediaKey(entry), title: entry.title, genre_ids: entry.genre_ids || [] })),
      },
      expected: {
        normalizedTitles: titles.map((title) => ({ title, normalized: normalizeWorkTitle(title) })),
        partInfo: titles.map((title) => ({ title, info: extractSeriesPartInfo(title) })),
        distinctPairs: [
          ['The Godfather', 'The Godfather Part II'],
          ['The Godfather Part II', 'The Godfather Part III'],
          ['Dune', 'Dune: Part Two'],
          ['Blade Runner', 'Blade Runner 2049'],
          ['Blade Runner', 'Blade Runner 2'],
        ].map(([a, b]) => ({ a, b, distinct: areDistinctSeriesParts(a, b) })),
        duplicateCandidates: detectDuplicateSavedItems(items).map((candidate) => ({
          pairId: candidate.pairId,
          primary: candidate.primaryItem.title,
          secondary: candidate.secondaryItem.title,
          mediaType: candidate.mediaType,
          titleSimilarity: round(candidate.titleSimilarity),
          combinedScore: round(candidate.combinedScore),
          reason: candidate.reason,
        })),
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-006 — Çoklu profil izolasyonu ve aktif profil
// ---------------------------------------------------------------------------
defineFixture(
  'P-006',
  'Çoklu profil: kayıtlar ve tercihler profil bazında izole, aktif profil deterministik',
  ['src/core/user-data-merge.ts', 'src/core/profile-id.ts'],
  ['reconcileUserDataDocumentsLossless'],
  'İki profilli iki belge birleştirilir; her profilin kayıtları kendi profilinde kalır, başka profilin verisi görünmez.',
  () => {
    const doc = (activeProfileId: string, profiles: any[], revision: number) => ({
      version: 3,
      schemaVersion: 4,
      activeProfileId,
      revision,
      updatedAt: T1,
      profiles,
    });
    const profileA = {
      id: 'profile-a',
      name: 'Fixture A',
      createdAt: T1,
      preferences: emptyPrefs({ hidden: ['movie:680'] }),
      items: [item(27205, 'movie', { title: 'Fixture Inception', status: 'completed', personal_rating: 9 })],
      favoriteActors: [{ id: 6193, name: 'Fixture Actor One', profile_path: null }],
    };
    const profileB = {
      id: 'profile-b',
      name: 'Fixture B',
      createdAt: T2,
      preferences: emptyPrefs({ disliked: ['tv:1399'] }),
      items: [item(1396, 'tv', { title: 'Fixture Breaking Bad', status: 'watching' })],
      favoriteActors: [{ id: 287, name: 'Fixture Actor Two', profile_path: null }],
    };
    const localDoc = doc('profile-a', [profileA], 3);
    const remoteDoc = doc('profile-b', [profileB], 5);

    const merged = reconcileUserDataDocumentsLossless(localDoc, remoteDoc);
    const mergedPreferLocal = reconcileUserDataDocumentsLossless(localDoc, remoteDoc, {
      preferActiveProfileFrom: 'local',
    });

    const summarize = (result: ReturnType<typeof reconcileUserDataDocumentsLossless>) => ({
      activeProfileId: result.mergedDoc.activeProfileId,
      profiles: result.mergedDoc.profiles
        .map((profile) => ({
          id: profile.id,
          items: (profile.items || []).map((entry) => makeMediaKey(entry)),
          hidden: profile.preferences?.hidden || [],
          disliked: profile.preferences?.disliked || [],
          favoriteActors: (profile.favoriteActors || []).map((actor) => actor.id),
        }))
        .sort((a, b) => a.id.localeCompare(b.id)),
    });

    return {
      input: {
        local: { activeProfileId: 'profile-a', profiles: [profileA.id] },
        remote: { activeProfileId: 'profile-b', profiles: [profileB.id] },
      },
      expected: {
        activeProfilePreferenceDefault: summarize(merged),
        activeProfilePreferenceLocal: summarize(mergedPreferLocal),
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-007 — Favori oyuncular ve yedek round-trip
// ---------------------------------------------------------------------------
defineFixture(
  'P-007',
  'Favori kişi/oyuncu normalizasyonu ve profil kapsamı',
  ['src/core/media/document-normalize.ts', 'src/core/user-data-merge.ts'],
  ['normalizeFavoriteActors', 'reconcileUserDataDocumentsLossless'],
  'Yinelenen favori oyuncu kayıtları tekilleşir; iki profilin favorileri birleşmez.',
  () => {
    const raw = [
      { id: 6193, name: 'Fixture Actor One', profile_path: '/a.jpg' },
      { id: '6193', name: 'Fixture Actor One (duplicate)' },
      { id: 287, name: 'Fixture Actor Two', profile_path: null, character: 'Fixture Role' },
      { id: 0, name: 'Invalid' },
      { name: 'No id' },
    ];
    return {
      input: { raw },
      expected: { normalized: normalizeFavoriteActors(raw) },
    };
  }
);

// ---------------------------------------------------------------------------
// P-008 — JSON yedek v1–v4 ayrıştırma ve sürüm kapısı
// ---------------------------------------------------------------------------
defineFixture(
  'P-008',
  'JSON yedek v1–v4: parse, normalizasyon ve sürüm hataları',
  ['src/core/media/backup-parse.ts', 'src/core/media/document-normalize.ts', 'src/core/media/document-types.ts'],
  ['parseBackupText', 'normalizeSavedItem', 'normalizeProfile'],
  'v1 (düz liste), v2 (tercihli), v3 (profiles), v4 (profiles + schemaVersion) ayrıştırılır; gelecek/metin sürüm ve profilsiz v4 reddedilir.',
  () => {
    const twoItems = [
      { id: 27205, media_type: 'movie', title: 'Fixture Inception', status: 'completed', personal_rating: 9, ratedAt: T1, completedAt: T1, addedAt: T1, updatedAt: T1 },
      { id: 1396, media_type: 'tv', title: 'Fixture Breaking Bad', status: 'watching', addedAt: T1, updatedAt: T2 },
    ];
    const profiles = [
      {
        id: 'profile-a',
        name: 'Fixture A',
        createdAt: T1,
        preferences: { disliked: ['tv:1399'], hidden: ['movie:680'], providers: [8], mood: 'merak', reminders: false, notified: [] },
        items: twoItems,
        favoriteActors: [{ id: 6193, name: 'Fixture Actor One' }],
        deleted_keys: { 'movie:603': RECENT_TOMBSTONE },
      },
      {
        id: 'profile-b',
        name: 'Fixture B',
        createdAt: T2,
        preferences: { disliked: [], hidden: [], providers: [], mood: '', reminders: false, notified: [] },
        items: [{ id: 550, media_type: 'movie', title: 'Fixture Fight Club', status: 'watchlist', addedAt: T2, updatedAt: T2 }],
      },
    ];
    const payloads = {
      v1: backupPayload(1, twoItems, { profileId: 'PROFILE-DEFAULT', profileName: 'Profilim' }),
      v2: backupPayload(2, twoItems, {
        profileId: 'profile-a',
        profileName: 'Fixture A',
        preferences: { disliked: ['tv:1399'], hidden: ['movie:680'], providers: [8], mood: 'merak' },
        favoriteActors: [{ id: 6193, name: 'Fixture Actor One' }],
      }),
      v3: { version: 3, activeProfileId: 'profile-b', profiles },
      v4: { version: 4, schemaVersion: 4, activeProfileId: 'profile-a', profiles, revision: 12 },
    };

    const summarize = (parsed: ReturnType<typeof parseBackupText>) => ({
      version: parsed.version,
      schemaVersion: parsed.schemaVersion,
      containsFullDocument: parsed.containsFullDocument,
      activeProfileId: parsed.activeProfileId,
      profileName: parsed.profileName,
      revision: parsed.revision ?? null,
      profiles: parsed.profiles.map((profile) => ({
        id: profile.id,
        itemKeys: profile.items.map((entry) => makeMediaKey(entry)),
        hidden: profile.preferences.hidden || [],
        disliked: profile.preferences.disliked || [],
        favoriteActors: (profile.favoriteActors || []).map((actor) => actor.id),
        deletedKeys: profile.deleted_keys || {},
      })),
      activeItems: parsed.items.map((entry) => makeMediaKey(entry)),
      deletedKeys: parsed.deletedKeys,
    });

    const errorCases: Array<{ name: string; text: string; error: string | null }> = [];
    const errorInputs: Array<{ name: string; text: string }> = [
      { name: 'future-version-v5', text: JSON.stringify(backupPayload(5, twoItems)) },
      { name: 'string-version', text: JSON.stringify({ ...backupPayload(1, twoItems), version: '4' }) },
      { name: 'v4-without-profiles', text: JSON.stringify({ version: 4, items: twoItems }) },
      { name: 'broken-json', text: '{ "version": 4, ' },
      { name: 'invalid-item-type', text: JSON.stringify(backupPayload(1, [{ id: 1, media_type: 'music', title: 'X' }])) },
    ];
    for (const candidate of errorInputs) {
      let error: string | null = null;
      try {
        parseBackupText(candidate.text);
      } catch (err) {
        error = err instanceof Error ? `${err.name}: ${err.message}` : String(err);
      }
      errorCases.push({ name: candidate.name, text: candidate.text, error });
    }

    return {
      input: { payloads, errorPayloads: errorInputs.map((entry) => ({ name: entry.name, text: entry.text })) },
      expected: {
        v1: summarize(parseBackupText(JSON.stringify(payloads.v1))),
        v2: summarize(parseBackupText(JSON.stringify(payloads.v2))),
        v3: summarize(parseBackupText(JSON.stringify(payloads.v3))),
        v4: summarize(parseBackupText(JSON.stringify(payloads.v4))),
        errorCases,
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-009 — Sezon/bölüm ilerlemesi
// ---------------------------------------------------------------------------
defineFixture(
  'P-009',
  'Sezon/bölüm ilerlemesi: bölüm işaretleme, sayaç ayarlama, kayıpsız birleştirme',
  ['src/core/season-progress.ts'],
  ['setEpisodeWatched', 'setSeasonWatchedCount', 'mergeSeasonProgressLossless', 'contiguousWatchedCount'],
  'Sırasız izleme korunur; bilinçli geri alma yeni damgayla kazanır, Math.max yalnızca damgasız legacy veride devreye girer.',
  () => {
    const show = item(1396, 'tv', {
      title: 'Fixture Breaking Bad',
      season_progress: { 1: 2 },
      watched_episodes: { 1: [1, 2] },
      progress_updated_at: { 1: T1 },
      season_episode_counts: { 1: 7, 2: 13 },
    });
    const afterEpisodeAdd = setEpisodeWatched(show, 1, 4, true, T2);
    const afterEpisodeRemove = setEpisodeWatched({ ...show, ...afterEpisodeAdd } as any, 1, 2, false, T3);
    const afterSeasonCount = setSeasonWatchedCount(show, 1, 5, T2);
    const reversal = setSeasonWatchedCount({ ...show, season_progress: { 1: 10 }, watched_episodes: { 1: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10] }, progress_updated_at: { 1: T1 } } as any, 1, 8, T3);

    const localNewer = {
      season_progress: { 1: 8 },
      watched_episodes: { 1: [1, 2, 3, 4, 5, 6, 7, 8] },
      progress_updated_at: { 1: T3 },
    };
    const remoteOlder = {
      season_progress: { 1: 10 },
      watched_episodes: { 1: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10] },
      progress_updated_at: { 1: T1 },
    };
    const legacyLocal = { season_progress: { 1: 4 }, watched_episodes: { 1: [1, 3, 4] } };
    const legacyRemote = { season_progress: { 1: 5 }, watched_episodes: { 1: [1, 2, 5] } };

    return {
      input: {
        base: { season_progress: show.season_progress, watched_episodes: show.watched_episodes, progress_updated_at: show.progress_updated_at },
        episodeAdd: { season: 1, episode: 4, watched: true, now: T2 },
        episodeRemove: { season: 1, episode: 2, watched: false, now: T3 },
        seasonCount: { season: 1, count: 5, now: T2 },
        reversal: { season: 1, count: 8, now: T3 },
        mergeInitial: { local: localNewer, remote: remoteOlder },
        mergeLegacy: { local: legacyLocal, remote: legacyRemote },
      },
      expected: {
        afterEpisodeAdd,
        afterEpisodeRemove,
        afterSeasonCount,
        reversal,
        contiguous: { ordered: contiguousWatchedCount([1, 2, 3]), unordered: contiguousWatchedCount([1, 3, 5]) },
        mergeWinnerNewer: mergeSeasonProgressLossless(localNewer as any, remoteOlder as any),
        mergeLegacyUnion: mergeSeasonProgressLossless(legacyLocal as any, legacyRemote as any),
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-010 — Öneri skoru bileşenleri
// ---------------------------------------------------------------------------
defineFixture(
  'P-010',
  'Öneri skoru bileşenleri: ağırlıklar, Bayes puanı, tür/hikâye/kadro/atmosfer/dönem benzerliği, lovedSim',
  ['src/core/cinetrack-core.ts', 'src/core/loved-similarity.ts'],
  [
    'RECOMMENDATION_WEIGHTS_V3',
    'bayesianRating',
    'actorFrequency',
    'pairMatchScore',
    'castHarmonyScore',
    'calculateGenreSim',
    'calculateStorySim',
    'calculateCastSim',
    'calculateAtmosphereSim',
    'calculateEraSim',
    'computeLovedSimilarityScore',
  ],
  'Saf skor bileşenleri sabit girdilerle çalıştırılır. Tam sıralama (top-N) canlı TMDB aday havuzu gerektirdiği için bu fixture kapsamı dışındadır.',
  () => {
    const loved = [
      {
        key: 'movie:27205',
        id: 27205,
        media_type: 'movie',
        title: 'Fixture Inception',
        genre_ids: [878, 28, 12],
        overviewTokens: new Set(['ruya', 'bilinc', 'zaman', 'katman', 'ekip']),
        castIds: [6193, 3894],
        directorIds: [525],
        collectionId: 1001,
        year: 2010,
        weight: 9,
      },
      {
        key: 'movie:603',
        id: 603,
        media_type: 'movie',
        title: 'Fixture Matrix',
        genre_ids: [878, 28],
        overviewTokens: new Set(['gerceklik', 'simulasyon', 'secim', 'makine']),
        castIds: [6384],
        directorIds: [9339],
        year: 1999,
        weight: 8,
      },
    ];
    const candidate = {
      id: 157336,
      media_type: 'movie',
      title: 'Fixture Interstellar',
      genre_ids: [878, 12, 18],
      overview: 'uzay zaman yerçekimi bilinc insanlık',
      release_date: '2014-11-05',
      cast: [{ id: 6193, name: 'Fixture Actor One', order: 0 }, { id: 1023, name: 'Fixture Actor Three', order: 1 }],
      crew: [{ id: 525, name: 'Fixture Director', job: 'Director' }],
      belongs_to_collection: { id: 1001, name: 'Fixture Collection' },
      runtime: 169,
      vote_average: 8.4,
      vote_count: 35000,
      popularity: 120,
    };

    const lovedSim = computeLovedSimilarityScore(candidate, loved as any);
    return {
      input: {
        weights: RECOMMENDATION_WEIGHTS_V3,
        bayesian: { rating: 8, voteCount: 1000, priorMean: 6.9, priorWeight: 500 },
        actor: { orderFrequency: 3 },
        pair: { a: 9, b: 7 },
        castHarmony: { pairScoresSum: 1.2 },
        genre: { candidate: [878, 12, 18], loved: [878, 28, 12] },
        story: { candidateTokens: ['uzay', 'zaman', 'bilinc', 'insanlik'], lovedTokens: ['ruya', 'bilinc', 'zaman', 'katman', 'ekip'] },
        cast: { candidateIds: [6193, 1023], lovedIds: [6193, 3894] },
        atmosphere: { candidateGenres: [878, 18], lovedGenres: [878, 53] },
        era: { candidateYear: 2014, lovedYear: 2010 },
        lovedSimilarity: { candidateKey: 'movie:157336', lovedKeys: loved.map((entry) => entry.key) },
      },
      expected: {
        weights: RECOMMENDATION_WEIGHTS_V3,
        bayesianRating: round(bayesianRating(8, 1000, 6.9, 500)),
        actorFrequency: round(actorFrequency(3)),
        pairMatchScore: round(pairMatchScore(9, 7)),
        castHarmonyScore: round(castHarmonyScore(1.2)),
        genreSim: round(calculateGenreSim([878, 12, 18], [878, 28, 12])),
        storySim: round(calculateStorySim(['uzay', 'zaman', 'bilinc', 'insanlik'], new Set(['ruya', 'bilinc', 'zaman', 'katman', 'ekip']))),
        castSim: round(calculateCastSim([6193, 1023], [6193, 3894])),
        atmosphereSim: round(calculateAtmosphereSim([878, 18], [878, 53])),
        eraSim: round(calculateEraSim(2014, 2010)),
        lovedSimilarity: {
          score: round(lovedSim.score),
          breakdown: lovedSim.breakdown,
        },
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-011 — Zevk metrikleri
// ---------------------------------------------------------------------------
defineFixture(
  'P-011',
  'Zevk profili metrikleri: puanlama olaylarından türetilen metrik değerleri',
  ['src/core/taste/profile-aggregator.ts', 'src/core/taste/feature-extractor.ts', 'src/core/taste/taxonomy.ts'],
  ['extractContentTasteItem', 'computeSingleMediaProfile'],
  'Sabit anonim olaylar ve içerik indeksiyle film profili üretilir; ilk 12 metrik değeri/kanıt sayısı kaydedilir.',
  () => {
    const metadata = [
      { contentId: 'movie:27205', mediaType: 'movie' as const, tmdbId: 27205, genreIds: [878, 28, 12], keywords: [{ id: 1, name: 'dream' }], runtime: 148, releaseDate: '2010-07-16' },
      { contentId: 'movie:603', mediaType: 'movie' as const, tmdbId: 603, genreIds: [878, 28], keywords: [{ id: 2, name: 'simulation' }], runtime: 136, releaseDate: '1999-03-31' },
      { contentId: 'movie:157336', mediaType: 'movie' as const, tmdbId: 157336, genreIds: [878, 12, 18], runtime: 169, releaseDate: '2014-11-05' },
    ];
    const contentIndex: Record<string, any> = {};
    for (const entry of metadata) {
      const extracted = extractContentTasteItem(entry);
      contentIndex[entry.contentId] = extracted;
    }
    const events = [
      { eventId: 'evt-1', contentId: 'movie:27205', eventType: 'rating_changed', payload: { previousValue: null, newValue: 9, ratingSource: 'numeric' }, recordedAt: T1, experiencedAt: T1, timeSource: 'actual', timePrecision: 'exact' },
      { eventId: 'evt-2', contentId: 'movie:603', eventType: 'rating_changed', payload: { previousValue: null, newValue: 8, ratingSource: 'numeric' }, recordedAt: T2, experiencedAt: T2, timeSource: 'actual', timePrecision: 'exact' },
      { eventId: 'evt-3', contentId: 'movie:157336', eventType: 'status_changed', payload: { previousValue: 'watchlist', newValue: 'completed' }, recordedAt: T2, experiencedAt: T2, timeSource: 'actual', timePrecision: 'exact' },
    ];
    const profile = computeSingleMediaProfile(events as any, 'movie', NOW, contentIndex);
    // Tüm metrik sözlüğü serileştirilir; yalnız kanıt kütlesi > 0 olanlar değil.
    // Böylece "metricCount" ile gerçek kapsam aynı sayıyı verir ve Android
    // tarafı sıfır kanıtlı metriklerin de aynı değeri ürettiğini doğrulayabilir.
    const metrics = Object.values(profile.metrics || {})
      .sort((a: any, b: any) => String(a.metricId).localeCompare(String(b.metricId)))
      .map((metric: any) => ({
        metricId: metric.metricId,
        affinity: round(Number(metric.affinity), 2),
        longTermAffinity: round(Number(metric.longTermAffinity), 2),
        recentAffinity: round(Number(metric.recentAffinity), 2),
        status: metric.status,
        evidence: {
          posMass: round(Number(metric.evidence.posMass), 4),
          negMass: round(Number(metric.evidence.negMass), 4),
          uncertainMass: round(Number(metric.evidence.uncertainMass), 4),
          topPositiveContentIds: metric.evidence.topPositiveContentIds,
          topNegativeContentIds: metric.evidence.topNegativeContentIds,
        },
      }));

    return {
      input: {
        asOf: NOW,
        events: events.map(({ eventId, contentId, eventType, recordedAt }) => ({ eventId, contentId, eventType, recordedAt })),
        contentIndexKeys: Object.keys(contentIndex),
      },
      expected: {
        mediaType: profile.mediaType,
        asOf: profile.asOf,
        metricCount: Object.keys(profile.metrics || {}).length,
        metrics,
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-012 — İlişki grafiği
// ---------------------------------------------------------------------------
defineFixture(
  'P-012',
  'İlişki grafiği: düğüm/kenar üretimi, tür ve skor',
  ['src/core/relationship-explorer.ts', 'src/core/relationship-semantics.ts'],
  ['precomputeRelationshipContent', 'buildRelationshipGraph'],
  'Sabit üç içerikli aday havuzundan graf üretilir; düğümler, kenar türleri ve yuvarlanmış skorlar kaydedilir.',
  () => {
    const candidates: any[] = [
      {
        id: 27205, media_type: 'movie', title: 'Fixture Inception', overview: 'ruya bilinc zaman katman ekip', genre_ids: [878, 28, 12],
        release_date: '2010-07-16', poster_path: '/inception.jpg',
        cast: [{ id: 6193, name: 'Fixture Actor One', character: 'Cobb' }, { id: 3894, name: 'Fixture Actor Two', character: 'Arthur' }],
        crew: [{ id: 525, name: 'Fixture Director', job: 'Director' }],
        belongs_to_collection: { id: 1001, name: 'Fixture Collection' },
      },
      {
        id: 157336, media_type: 'movie', title: 'Fixture Interstellar', overview: 'uzay zaman bilinc insanlik yerçekimi', genre_ids: [878, 12, 18],
        release_date: '2014-11-05', poster_path: '/interstellar.jpg',
        cast: [{ id: 6193, name: 'Fixture Actor One', character: 'Cooper' }, { id: 1023, name: 'Fixture Actor Three', character: 'Brand' }],
        crew: [{ id: 525, name: 'Fixture Director', job: 'Director' }],
        belongs_to_collection: { id: 1001, name: 'Fixture Collection' },
      },
      {
        id: 603, media_type: 'movie', title: 'Fixture Matrix', overview: 'gerceklik simulasyon secim makine', genre_ids: [878, 28],
        release_date: '1999-03-31', poster_path: '/matrix.jpg',
        cast: [{ id: 6384, name: 'Fixture Actor Four', character: 'Neo' }],
        crew: [{ id: 9339, name: 'Fixture Director Two', job: 'Director' }],
      },
    ];
    const savedItems = [
      item(27205, 'movie', { title: 'Fixture Inception', status: 'completed', personal_rating: 9, genre_ids: [878, 28, 12], cast: candidates[0].cast, crew: candidates[0].crew, release_date: '2010-07-16' }),
    ];
    const graph = buildRelationshipGraph({
      mode: 'relationships',
      profileId: 'profile-a',
      candidates,
      savedItems,
      preferences: emptyPrefs(),
      mediaFilter: 'all',
      // Odak içerik verilmezse graf boş döner (kaynak düğüm belirlenemez).
      sourceKey: 'movie:27205',
      favoriteActorIds: [6193],
      genreNames: { 878: 'Bilim Kurgu', 28: 'Aksiyon', 12: 'Macera', 18: 'Dram' },
      maxNodes: 10,
      maxLinks: 20,
    });

    return {
      input: {
        mode: 'relationships',
        profileId: 'profile-a',
        candidateKeys: candidates.map((entry) => makeMediaKey(entry)),
        savedKeys: savedItems.map((entry) => makeMediaKey(entry)),
        favoriteActorIds: [6193],
        sourceKey: 'movie:27205',
        maxNodes: 10,
        maxLinks: 20,
      },
      expected: {
        modelVersion: (graph as any).modelVersion ?? null,
        schemaVersion: (graph as any).schemaVersion ?? null,
        nodeCount: graph.nodes.length,
        nodes: graph.nodes.map((node: any) => ({ id: node.id, title: node.title, type: node.type })),
        linkCount: graph.links.length,
        links: graph.links.map((link: any) => ({
          source: link.source,
          target: link.target,
          type: link.type,
          score: round(Number(link.score ?? 0)),
        })),
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-013 — Profil metrikleri (gerçek Stats bileşeni SSR ile çalıştırılır)
// ---------------------------------------------------------------------------
defineFixture(
  'P-013',
  'Profil metrikleri — Stats bileşeninin gerçek çıktısı',
  ['src/components/Stats.tsx', 'src/core/exporters.ts', 'src/utils/helpers.ts'],
  [
    'Stats (React bileşeni, renderToStaticMarkup)',
    'buildTasteDnaProfile',
    'calculateItemWatchMinutes',
  ],
  'Beklenen değerler Stats bileşeni sunucu tarafında render edilerek okundu; hesaplama yeniden yazılmadı. Render saati 2026-12-05 olarak sabitlendi çünkü bileşen "bu yıl" sayacı için new Date() kullanır.',
  () => {
    const items = [
      { id: 550, media_type: 'movie', title: 'Fixture Film A', status: 'completed', genre_ids: [18, 878], runtime: 139, personal_rating: 9, addedAt: '2026-01-05T00:00:00.000Z', release_date: '2010-07-15' },
      { id: 1399, media_type: 'tv', title: 'Fixture Dizi A', status: 'watching', genre_ids: [18, 10765], episode_run_time: [57], episodes_watched: 6, personal_rating: 8, addedAt: '2026-02-10T00:00:00.000Z', first_air_date: '2011-04-17' },
      { id: 603, media_type: 'movie', title: 'Fixture Film B', status: 'completed', genre_ids: [878, 28], runtime: 136, personal_rating: 7, addedAt: '2025-12-01T00:00:00.000Z', release_date: '1999-03-31' },
      { id: 680, media_type: 'movie', title: 'Fixture Film C', status: 'completed', genre_ids: [80, 53], personal_rating: 6, addedAt: '2026-03-02T00:00:00.000Z', release_date: '1994-09-10' },
      { id: 13, media_type: 'movie', title: 'Fixture Film D', status: 'completed', genre_ids: [35, 18], runtime: 142, personal_rating: 8, addedAt: '2026-03-03T00:00:00.000Z', release_date: '1994-06-23' },
      { id: 27205, media_type: 'movie', title: 'Fixture Film E', status: 'watchlist', genre_ids: [878, 12], runtime: 148, personal_rating: '', addedAt: '2026-03-04T00:00:00.000Z', release_date: '2010-07-16' },
      { id: 238, media_type: 'movie', title: 'Fixture Film F', status: 'completed', genre_ids: [18, 80], runtime: 175, personal_rating: 10, addedAt: '2024-11-11T00:00:00.000Z', release_date: '1972-03-14' },
      { id: 1396, media_type: 'tv', title: 'Fixture Dizi B', status: 'completed', genre_ids: [18], episode_run_time: [49], number_of_episodes: 62, personal_rating: 9, addedAt: '2026-04-01T00:00:00.000Z', first_air_date: '2008-01-20' },
      { id: 66732, media_type: 'tv', title: 'Fixture Dizi C', status: 'watching', genre_ids: [18, 10765], episode_run_time: [51], episodes_watched: 8, personal_rating: 7, addedAt: '2026-04-02T00:00:00.000Z', first_air_date: '2016-07-15' },
      { id: 71446, media_type: 'tv', title: 'Fixture Dizi D', status: 'watchlist', genre_ids: [80, 18], episode_run_time: [50], personal_rating: '', addedAt: '2025-10-09T00:00:00.000Z', first_air_date: '2017-05-02' },
      { id: 456, media_type: 'movie', title: 'Fixture Film G', status: 'completed', genre_ids: [10749, 18], runtime: 96, personal_rating: 5, addedAt: '2026-05-06T00:00:00.000Z', release_date: '2019-10-02' },
      { id: 100, media_type: 'tv', title: 'Fixture Dizi E', status: 'watching', genre_ids: [10759, 16], episode_run_time: [24], episodes_watched: 3, personal_rating: 8, addedAt: '2026-05-07T00:00:00.000Z', first_air_date: '2021-11-06' },
    ] as any[];

    // "Bu yıl" sayacı gerçek saatten gelir; sonucu deterministik yapmak için
    // render süresince Date sabitlenir ve sonra geri yüklenir.
    const RealDate = Date;
    const frozenNow = NOW;
    class FrozenDate extends RealDate {
      constructor(...args: any[]) {
        // @ts-expect-error — değişken argümanlı Date yapıcısı
        if (args.length === 0) super(frozenNow);
        // @ts-expect-error — değişken argümanlı Date yapıcısı
        else super(...args);
      }
      static now() {
        return RealDate.parse(frozenNow);
      }
    }
    (FrozenDate as any).parse = RealDate.parse;
    (FrozenDate as any).UTC = RealDate.UTC;

    let markup = '';
    const globalAny = globalThis as any;
    globalAny.Date = FrozenDate;
    try {
      markup = renderToStaticMarkup(React.createElement(Stats, { items, profileName: 'Parity Profil' }));
    } finally {
      globalAny.Date = RealDate;
    }

    const clean = (value: string): string =>
      value
        .replace(/<[^>]*>/g, '')
        .replace(/&amp;/g, '&')
        .replace(/&lt;/g, '<')
        .replace(/&gt;/g, '>')
        .replace(/&quot;/g, '"')
        .replace(/&#39;/g, "'")
        .replace(/&#x27;/g, "'")
        .replace(/&nbsp;/g, ' ')
        .trim();

    const labels = [...markup.matchAll(/<span class="stat-label">([\s\S]*?)<\/span>/g)].map((m) => clean(m[1]));
    const values = [...markup.matchAll(/<div class="stat-value[^"]*"[^>]*>([\s\S]*?)<\/div>/g)].map((m) => clean(m[1]));
    const statCards = labels.map((label, index) => ({ label, value: values[index] ?? null }));

    const profileName = markup.match(/taste-dna-summary-profile">· ([\s\S]*?)<\/span>/);
    const era = markup.match(/taste-dna-era-label">([\s\S]*?)<\/span>/);
    const traits = [...markup.matchAll(/taste-dna-trait-label">([\s\S]*?)<\/div><div class="taste-dna-trait-value">([\s\S]*?)<\/div><div class="taste-dna-trait-detail">([\s\S]*?)<\/div>/g)].map((m) => ({
      label: clean(m[1]),
      value: clean(m[2]),
      detail: clean(m[3]),
    }));
    const topGenres = markup.match(/taste-dna-genres-values">([\s\S]*?)<\/span>/);

    return {
      input: {
        items,
        profileName: 'Parity Profil',
        renderedAt: NOW,
        genresMap: 'FALLBACK_GENRE_NAMES (Genresiz tür kimlikleri bileşen içindeki sabit eşlemeden çözülür)',
      },
      expected: {
        statCards,
        tasteDna: profileName
          ? {
              profileName: clean(profileName[1]),
              dominantEra: era ? clean(era[1]) : null,
              signatureTraits: traits,
              topGenresText: topGenres ? clean(topGenres[1]) : null,
            }
          : null,
        notes: 'Değerler render edilen HTML\'den okundu. 35 zevk metriği ayrıca P-011\'de tam sözlük olarak yer alır.',
      },
    };
  }
);

// ---------------------------------------------------------------------------
// P-014 — Çevrimdışı aday havuzuyla Top-N öneri sıralaması
// ---------------------------------------------------------------------------
defineFixture(
  'P-014',
  'Top-N öneri sıralaması — sabit çevrimdışı aday havuzu',
  ['src/modules/recommendations/pipeline.ts', 'src/core/cinetrack-core.ts'],
  ['scoreRecommendationPool', 'selectRecommendationBatch', 'buildTasteProfileV3', 'scoreCandidatesV3', 'selectBalancedRecommendations'],
  'Aday havuzu sabittir; canlı TMDB çağrısı yoktur. Eşit puanlı iki aday, eksik metadataya sahip bir aday, kayıtlı/gizlenen/ilgilenilmeyen ve son önerilen dışlamaları ile film/dizi filtreleri kapsanır.',
  () => {
    const prefs = { disliked: ['movie:999'], hidden: ['tv:999'], providers: [], mood: '', reminders: false, notified: [] };
    const savedItems = [
      { id: 111, media_type: 'movie', title: 'Kayıtlı Film', status: 'completed', genre_ids: [18], vote_average: 8, vote_count: 1000, personal_rating: 8 },
      { id: 222, media_type: 'tv', title: 'Kayıtlı Dizi', status: 'watching', genre_ids: [18], vote_average: 8, vote_count: 1000, personal_rating: 7 },
    ] as any[];
    const make = (id: number, media: 'movie' | 'tv', over: Record<string, any> = {}) => ({
      id,
      media_type: media,
      title: `Fixture ${media === 'movie' ? 'Film' : 'Dizi'} ${id}`,
      genre_ids: media === 'movie' ? [18, 878] : [18, 10765],
      vote_average: 8,
      vote_count: 1500,
      popularity: 40,
      overview: 'Sabit çevrimdışı aday açıklaması.',
      release_date: media === 'movie' ? '2014-11-07' : undefined,
      first_air_date: media === 'tv' ? '2014-10-05' : undefined,
      runtime: media === 'movie' ? 121 : undefined,
      episode_run_time: media === 'tv' ? [52] : undefined,
      ...over,
    });
    const candidates = [
      make(301, 'movie'),
      make(302, 'movie'),
      make(303, 'movie', { vote_average: 8, vote_count: 1500 }), // 302 ile birebir eşit puan
      make(304, 'movie', { genre_ids: [], vote_average: 0, vote_count: 0, popularity: 0, overview: '' }), // eksik metadata
      make(305, 'movie', { genre_ids: [35], vote_average: 6.4, vote_count: 300, popularity: 12 }),
      make(306, 'movie', { genre_ids: [27], vote_average: 7.1, vote_count: 900, popularity: 25 }),
      make(401, 'tv'),
      make(402, 'tv', { genre_ids: [35], vote_average: 7.5, vote_count: 700, popularity: 30 }),
      make(403, 'tv', { genre_ids: [16], vote_average: 8.6, vote_count: 5000, popularity: 90 }),
      make(111, 'movie', { title: 'Kayıtlı Film' }), // kütüphanede → dışlanmalı
      make(999, 'movie', { title: 'İlgilenilmeyen Film' }), // disliked → dışlanmalı
      make(998, 'movie', { title: 'Son Önerilen Film' }), // lastRecommended → ring1 / dışlanmalı
    ] as any[];

    const profile = buildTasteProfileV3(savedItems, { now: Date.parse(NOW), dislikedKeys: prefs.disliked });
    const tasteMap = {
      profileId: 'parity-profile',
      updatedAt: NOW,
      entries: {},
      archivedEntries: {},
      lastRecommendedKeys: ['movie:998'],
      lastBatchTimestamp: NOW,
    } as any;
    const genresMap = { 18: 'Dram', 878: 'Bilim Kurgu', 10765: 'Bilim Kurgu & Fantazi', 35: 'Komedi', 27: 'Korku', 16: 'Animasyon' };

    const poolResult = scoreRecommendationPool({
      candidates,
      profile,
      savedItems,
      preferences: prefs as any,
      genresMap,
      tasteMap,
      targetType: 'all',
      isFilteredView: false,
      shortlistSize: 6,
      now: NOW,
    });

    const scored = poolResult.scored.map((entry: any) => ({
      key: makeMediaKey(entry.candidate),
      mediaType: resolveMediaType(entry.candidate),
      score: round(Number(entry.score), 4),
      ring: entry.ring ?? null,
    }));

    const movies = poolResult.scored.filter((entry: any) => resolveMediaType(entry.candidate) === 'movie');
    const tv = poolResult.scored.filter((entry: any) => resolveMediaType(entry.candidate) === 'tv');
    const runSelection = (targetType: 'all' | 'movie' | 'tv', targetTotal: number) => {
      const result = selectRecommendationBatch({
        targetType,
        isFilteredView: false,
        tasteMap,
        lastRecommendedKeys: tasteMap.lastRecommendedKeys,
        savedItems,
        preferences: prefs as any,
        enrichedMovies: movies,
        enrichedTv: tv,
        remainingMovies: [],
        remainingTv: [],
        targetTotal,
      });
      return {
        targetType,
        targetTotal,
        pickedKeys: result.picked.map((entry: any) => makeMediaKey(entry.candidate ?? entry)),
        displayCount: result.displayItems.length,
        explanation: result.explanation,
      };
    };

    return {
      input: {
        candidates: candidates.map((c) => ({ id: c.id, mediaType: c.media_type, title: c.title, genreIds: c.genre_ids, voteAverage: c.vote_average, voteCount: c.vote_count })),
        savedKeys: savedItems.map((s) => makeMediaKey(s)),
        preferences: { disliked: prefs.disliked, hidden: prefs.hidden },
        lastRecommendedKeys: tasteMap.lastRecommendedKeys,
        genresMap,
        now: NOW,
      },
      expected: (() => {
        const top5All = runSelection('all', 5);
        const top3Movies = runSelection('movie', 3);
        const top3Tv = runSelection('tv', 3);
        const excludedKeys = ['movie:111', 'movie:999', 'movie:998'];
        const allPicked = [...top5All.pickedKeys, ...top3Movies.pickedKeys, ...top3Tv.pickedKeys];
        return {
          scored,
          top5All,
          top3Movies,
          top3Tv,
          excludedKeys,
          excludedNotPicked: excludedKeys.every((key) => !allPicked.includes(key)),
          mediaFilterRespected:
            top3Movies.pickedKeys.every((key) => key.startsWith('movie:')) &&
            top3Tv.pickedKeys.every((key) => key.startsWith('tv:')),
          // Gerçek HTML davranışı: targetTotal dengeli seçimde sert üst sınır değildir.
          targetTotalRespected: top5All.pickedKeys.length <= 5,
          tieNote: 'movie:301, movie:302 ve movie:303 aynı sinyallere sahiptir; skor eşitliği ve seçim sırası deterministik kalmalıdır.',
        };
      })(),
    };
  }
);

// ---------------------------------------------------------------------------
// Manifest
// ---------------------------------------------------------------------------
const manifest = {
  generatedBy: 'scripts/generate-parity-fixtures.ts',
  htmlRef: HTML_REF,
  outputDirectory: 'android/app/src/test/resources/parity',
  rule: 'Beklenen değerler elle yazılmadı; HTML kaynak fonksiyonları çalıştırılarak üretildi.',
  fixtures: results,
};
writeFileSync(path.join(OUT_DIR, 'p000-fixture-manifest.json'), `${JSON.stringify(manifest, null, 2)}\n`, 'utf8');

const failed = results.filter((entry) => entry.status === 'error');
console.log(`\n[fixture-generator] ${results.length - failed.length}/${results.length} fixture üretildi.`);
if (failed.length > 0) {
  console.error('[fixture-generator] Üretilemeyen fixture(lar):');
  for (const entry of failed) console.error(`  - ${entry.fixtureId}: ${entry.error}`);
  process.exitCode = 1;
}
