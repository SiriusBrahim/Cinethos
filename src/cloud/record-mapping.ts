/**
 * Aşama 7 — Yerel profil verisi ile bulut kayıtları arasındaki dönüşüm.
 *
 * Yerel veri modeli (profiles + items + tombstone'lar) değiştirilmez; bulut
 * yalnızca aynı bilgiyi kayıt kayıt taşır. Böylece geçiş sırasında mevcut
 * yerel veri kaybolmaz ve bulut sisteminden vazgeçilirse yerel kullanım aynen
 * sürer.
 */

import { makeMediaKey } from '../core/keys.ts';
import type { FavoriteActorInfo, Preferences, Profile, SavedItem } from '../core/media/types.ts';
import { recordsEquivalent, stableStringify } from './merge.ts';
import type { CloudRecord } from './types.ts';

export const PREFERENCES_KEY = 'preferences';

export function profileRecordId(profileId: string): string {
  return `${profileId}:profile:${PREFERENCES_KEY}`;
}

export function itemRecordId(profileId: string, mediaKey: string): string {
  return `${profileId}:item:${mediaKey}`;
}

export function mediaKeyOfItem(item: SavedItem): string {
  try {
    return makeMediaKey(item.media_type, item.id);
  } catch {
    return `${item.media_type}:${String(item.id)}`;
  }
}

interface ProfileLike {
  readonly id: string;
  readonly name?: string;
  readonly createdAt?: string;
  readonly preferences: Preferences;
  readonly items?: readonly SavedItem[];
  readonly favoriteActors?: readonly FavoriteActorInfo[];
  readonly isDemo?: boolean;
  readonly deleted_keys?: Record<string, string>;
}

export interface BuildCloudRecordsInput {
  readonly profiles: readonly ProfileLike[];
  readonly deviceId: string;
  readonly nowIso: string;
  /** Önceki senkronizasyon görüntüsü: sürüm numarasını yalnızca gerçek değişimde artırır. */
  readonly previous?: Readonly<Record<string, CloudRecord>>;
}

function revisionFor(
  id: string,
  next: Omit<CloudRecord, 'revision'>,
  previous: Readonly<Record<string, CloudRecord>> | undefined
): number {
  const base = previous?.[id];
  if (!base) return 1;
  if (recordsEquivalent({ ...next, revision: base.revision }, base)) return base.revision;
  return base.revision + 1;
}

/**
 * Yerel profilleri bulut kayıtlarına çevirir. Aynı içerik tekrar üretildiğinde
 * sürüm artmaz; bu, tekrarlanan senkronizasyonların sahte çakışma üretmesini
 * engeller.
 */
export function buildCloudRecords(input: BuildCloudRecordsInput): CloudRecord[] {
  const records: CloudRecord[] = [];
  const seenTombstones = new Set<string>();

  for (const profile of input.profiles) {
    if (!profile || !profile.id) continue;
    const profileId = profile.id;

    const profilePayload = {
      name: profile.name ?? 'Profilim',
      createdAt: profile.createdAt ?? null,
      preferences: profile.preferences ?? null,
      favoriteActors: profile.favoriteActors ?? [],
      isDemo: Boolean(profile.isDemo),
    };
    const profileIdKey = profileRecordId(profileId);
    const profileBase = {
      id: profileIdKey,
      profileId,
      kind: 'profile' as const,
      key: PREFERENCES_KEY,
      updatedAt: input.nowIso,
      deletedAt: null,
      deviceId: input.deviceId,
      payload: profilePayload as unknown as Record<string, unknown>,
    };
    records.push({
      ...profileBase,
      revision: revisionFor(profileIdKey, profileBase, input.previous),
    });

    for (const item of profile.items ?? []) {
      if (!item || item.id === undefined || item.id === null) continue;
      const mediaKey = mediaKeyOfItem(item);
      const id = itemRecordId(profileId, mediaKey);
      const itemBase = {
        id,
        profileId,
        kind: 'item' as const,
        key: mediaKey,
        updatedAt: item.updatedAt || input.nowIso,
        deletedAt: null,
        deviceId: input.deviceId,
        payload: item as unknown as Record<string, unknown>,
      };
      records.push({ ...itemBase, revision: revisionFor(id, itemBase, input.previous) });
    }

    // Silme işaretleri: yerelde silinmiş kayıtlar buluta da tombstone olarak
    // gider, böylece başka bir cihazda yeniden ortaya çıkmaz.
    const deletedKeys = profile.deleted_keys ?? {};
    for (const [mediaKey, deletedAt] of Object.entries(deletedKeys)) {
      if (!mediaKey) continue;
      const id = itemRecordId(profileId, mediaKey);
      if (seenTombstones.has(id)) continue;
      seenTombstones.add(id);
      const tombstoneBase = {
        id,
        profileId,
        kind: 'item' as const,
        key: mediaKey,
        updatedAt: deletedAt || input.nowIso,
        deletedAt: deletedAt || input.nowIso,
        deviceId: input.deviceId,
        payload: null,
      };
      records.push({
        ...tombstoneBase,
        revision: revisionFor(id, tombstoneBase, input.previous),
      });
    }
  }

  return records;
}

export interface ApplyCloudRecordsInput {
  readonly profiles: readonly ProfileLike[];
  readonly activeProfileId: string;
  readonly records: readonly CloudRecord[];
  readonly nowIso: string;
}

export interface ApplyCloudRecordsResult {
  readonly profiles: Profile[];
  readonly activeProfileId: string;
  readonly appliedItems: number;
  readonly removedItems: number;
  readonly createdProfiles: number;
}

/**
 * Sunucudan gelen kayıtları yerel profillere uygular (saf fonksiyon).
 * Girdi profilleri değiştirilmez. Silme işaretleri hem listeden çıkarır hem
 * `deleted_keys`'e yazılır; böylece sonraki senkronizasyonlarda diriltilmez.
 */
export function applyCloudRecordsToProfiles(
  input: ApplyCloudRecordsInput
): ApplyCloudRecordsResult {
  const byId = new Map<string, Profile>();
  let createdProfiles = 0;

  for (const profile of input.profiles) {
    if (!profile || !profile.id) continue;
    byId.set(profile.id, {
      ...(profile as unknown as Profile),
      items: [...(profile.items ?? [])],
      favoriteActors: [...(profile.favoriteActors ?? [])],
      ...(profile.deleted_keys ? { deleted_keys: { ...profile.deleted_keys } } : {}),
    });
  }

  let appliedItems = 0;
  let removedItems = 0;
  const touched = new Set<string>();

  for (const record of input.records) {
    if (!record || !record.profileId) continue;
    let profile = byId.get(record.profileId);
    if (!profile) {
      profile = {
        id: record.profileId,
        name: 'Profilim',
        createdAt: input.nowIso,
        preferences: { disliked: [], hidden: [], providers: [], mood: '', reminders: false, notified: [] },
        items: [],
        favoriteActors: [],
      } as unknown as Profile;
      byId.set(record.profileId, profile);
      createdProfiles += 1;
    }
    touched.add(record.profileId);

    if (record.kind === 'profile') {
      const payload = (record.payload ?? {}) as Record<string, unknown>;
      if (record.deletedAt) continue;
      if (typeof payload.name === 'string' && payload.name.trim()) profile.name = payload.name;
      if (payload.preferences && typeof payload.preferences === 'object') {
        profile.preferences = payload.preferences as Preferences;
      }
      if (Array.isArray(payload.favoriteActors)) {
        profile.favoriteActors = payload.favoriteActors as FavoriteActorInfo[];
      }
      if (typeof payload.createdAt === 'string') profile.createdAt = payload.createdAt;
      profile.isDemo = Boolean(payload.isDemo);
      continue;
    }

    if (record.kind !== 'item') continue;
    const key = record.key;
    const items = profile.items ?? [];
    const existingIndex = items.findIndex((item) => mediaKeyOfItem(item) === key);

    if (record.deletedAt) {
      if (existingIndex >= 0) {
        items.splice(existingIndex, 1);
        removedItems += 1;
      }
      profile.deleted_keys = { ...(profile.deleted_keys ?? {}), [key]: record.deletedAt };
      continue;
    }

    if (!record.payload) continue;
    const incoming = record.payload as unknown as SavedItem;
    if (existingIndex >= 0) {
      // Yerelde daha yeni bir düzenleme varsa ezme; çakışma planlayıcı yakalar.
      items[existingIndex] = { ...items[existingIndex], ...incoming } as SavedItem;
    } else {
      items.push(incoming);
      appliedItems += 1;
    }
    if (profile.deleted_keys && profile.deleted_keys[key]) {
      const next = { ...profile.deleted_keys };
      delete next[key];
      profile.deleted_keys = next;
    }
  }

  const profiles = [...byId.values()].map((profile) => ({
    ...profile,
    items: profile.items ?? [],
  }));

  let activeProfileId = input.activeProfileId;
  if (!profiles.some((profile) => profile.id === activeProfileId)) {
    activeProfileId = profiles[0]?.id ?? activeProfileId;
  }

  return { profiles, activeProfileId, appliedItems, removedItems, createdProfiles };
}

/** Kayıt kümesinin içerik özeti (senkronizasyon görüntüsü saklamak için). */
export function snapshotRecordDigest(records: readonly CloudRecord[]): string {
  return stableStringify(
    [...records]
      .map((record) => ({ id: record.id, revision: record.revision, deletedAt: record.deletedAt }))
      .sort((a, b) => (a.id < b.id ? -1 : a.id > b.id ? 1 : 0))
  );
}
