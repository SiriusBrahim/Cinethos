import type { LegacyBrowserSnapshot } from './legacy-browser-snapshot.ts';

export type LegacyRecordKind = 'items' | 'favoriteActors' | 'tombstones';

export interface LegacyProfileInventory {
  rawProfileId: string;
  name: string;
  storageKeys: {
    items: string;
    preferences: string;
    favoriteActors: string;
    tombstones: string;
  };
  counts: {
    items: number;
    favoriteActors: number;
    tombstones: number;
  };
  keys: Record<LegacyRecordKind, string[]>;
  preferences: unknown;
  theme: string | null;
  malformed: string[];
}

export interface LegacyBrowserInventory {
  profileDefinitionCount: number;
  activeProfileId: string | null;
  cinemaKunyeCount: number;
  profiles: LegacyProfileInventory[];
  unclassifiedLocalStorageKeys: string[];
  indexedDbStores: Array<{ databaseName: string; storeName: string; entryCount: number }>;
  issues: string[];
}

export interface CategoryComparison {
  sourceCount: number;
  roomCount: number;
  missingInRoom: string[];
  extraInRoom: string[];
  payloadConflicts: string[];
}

export interface ProfileComparison {
  rawProfileId: string;
  roomProfileId: string | null;
  status: 'matched' | 'missing-in-room' | 'unresolved-id-mapping';
  items: CategoryComparison;
  favoriteActors: CategoryComparison;
  tombstones: CategoryComparison;
  preferencesMatch: boolean | null;
  themeMatch: boolean | null;
}

export interface LegacyRoomComparison {
  /** Profiles expected to be present in the single-profile Room target. */
  sourceProfileCount: number;
  /** All profile definitions found in the browser snapshot, including empty shells. */
  sourceDefinitionCount: number;
  ignoredEmptyProfileIds: string[];
  roomProfileCount: number;
  profiles: ProfileComparison[];
  roomOnlyProfileIds: string[];
  sourceActiveProfileId: string | null;
  roomActiveProfileId: string | null;
  activeProfileStatus: 'matched' | 'missing-in-room' | 'unresolved-id-mapping' | 'unknown';
  cinemaKunye: CategoryComparison;
  inventoryIssues: string[];
  migrationReady: false;
}

const PROFILE_DEFINITIONS_KEY = 'cinetrack.profiles.v1';
const ACTIVE_PROFILE_KEY = 'cinetrack.activeProfile.v1';
const CINEMA_KUNYE_KEY = 'ct:cinema-kunye';

function parseJson(value: string | undefined): { ok: true; value: unknown } | { ok: false } {
  if (value === undefined) return { ok: true, value: undefined };
  try {
    return { ok: true, value: JSON.parse(value) as unknown };
  } catch {
    return { ok: false };
  }
}

function canonicalJson(value: unknown): string {
  if (value === null || typeof value !== 'object') return JSON.stringify(value) ?? 'undefined';
  if (Array.isArray(value)) return `[${value.map(canonicalJson).join(',')}]`;
  const record = value as Record<string, unknown>;
  return `{${Object.keys(record).sort().map((key) => `${JSON.stringify(key)}:${canonicalJson(record[key])}`).join(',')}}`;
}

function recordKey(kind: LegacyRecordKind, value: unknown): string | null {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return null;
  const record = value as Record<string, unknown>;
  if (kind === 'items') {
    if ((record.media_type !== 'movie' && record.media_type !== 'tv') || record.id == null) return null;
    return `${record.media_type}:${String(record.id)}`;
  }
  if (kind === 'favoriteActors') {
    if (record.id == null) return null;
    return String(record.id);
  }
  return null;
}

function makeCategory(
  source: readonly { key: string; value: unknown }[],
  room: readonly { key: string; value: unknown }[],
): CategoryComparison {
  const sourceMap = new Map(source.map((entry) => [entry.key, entry.value]));
  const roomMap = new Map(room.map((entry) => [entry.key, entry.value]));
  const sourceKeys = [...sourceMap.keys()].sort();
  const roomKeys = [...roomMap.keys()].sort();
  const sourceSet = new Set(sourceKeys);
  const roomSet = new Set(roomKeys);
  const common = sourceKeys.filter((key) => roomSet.has(key));
  return {
    sourceCount: source.length,
    roomCount: room.length,
    missingInRoom: sourceKeys.filter((key) => !roomSet.has(key)),
    extraInRoom: roomKeys.filter((key) => !sourceSet.has(key)),
    payloadConflicts: common.filter((key) => canonicalJson(sourceMap.get(key)) !== canonicalJson(roomMap.get(key))),
  };
}

/**
 * Read-only inventory of the known legacy profile localStorage contract.
 * Raw profile IDs are retained exactly; this function intentionally does not
 * normalize them or merge profiles that may normalize to the same ID.
 */
export function inspectLegacyBrowserSnapshot(snapshot: LegacyBrowserSnapshot): LegacyBrowserInventory {
  const values = new Map(snapshot.localStorage.entries.map(({ key, value }) => [key, value]));
  const issues: string[] = [];
  const definitions = parseJson(values.get(PROFILE_DEFINITIONS_KEY));
  if (!definitions.ok) {
    issues.push(`Malformed JSON in ${PROFILE_DEFINITIONS_KEY}`);
  }
  const rawProfiles = definitions.ok && Array.isArray(definitions.value) ? definitions.value : [];
  if (definitions.ok && definitions.value !== undefined && !Array.isArray(definitions.value)) {
    issues.push(`${PROFILE_DEFINITIONS_KEY} is not an array`);
  }

  const seen = new Set<string>();
  const profiles: LegacyProfileInventory[] = [];
  const classified = new Set<string>([PROFILE_DEFINITIONS_KEY]);

  for (const [index, raw] of rawProfiles.entries()) {
    if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
      issues.push(`Profile definition at index ${index} is not an object`);
      continue;
    }
    const definition = raw as Record<string, unknown>;
    if (typeof definition.id !== 'string' || !definition.id) {
      issues.push(`Profile definition at index ${index} has no string ID`);
      continue;
    }
    const rawProfileId = definition.id;
    if (seen.has(rawProfileId)) issues.push(`Duplicate raw profile ID: ${rawProfileId}`);
    seen.add(rawProfileId);

    const storageKeys = {
      items: `cinetrack.profile.${rawProfileId}.watchlist.v1`,
      preferences: `cinetrack.profile.${rawProfileId}.preferences.v1`,
      favoriteActors: `cinetrack_fav_actors_${rawProfileId}`,
      tombstones: `cinetrack_deleted_keys_${rawProfileId}`,
    };
    Object.values(storageKeys).forEach((key) => classified.add(key));
    const malformed: string[] = [];
    const readArray = (kind: 'items' | 'favoriteActors'): { key: string; value: unknown }[] => {
      const parsed = parseJson(values.get(storageKeys[kind]));
      if (!parsed.ok) {
        malformed.push(kind);
        return [];
      }
      if (parsed.value === undefined) return [];
      if (!Array.isArray(parsed.value)) {
        malformed.push(kind);
        return [];
      }
      const records: { key: string; value: unknown }[] = [];
      const seenKeys = new Set<string>();
      for (const [recordIndex, value] of parsed.value.entries()) {
        const key = recordKey(kind, value);
        if (key === null) {
          malformed.push(`${kind}[${recordIndex}]`);
          continue;
        }
        if (seenKeys.has(key)) malformed.push(`duplicate:${kind}:${key}`);
        seenKeys.add(key);
        records.push({ key, value });
      }
      return records;
    };
    const items = readArray('items');
    const favoriteActors = readArray('favoriteActors');

    const rawPreferences = values.get(storageKeys.preferences);
    const parsedPreferences = parseJson(rawPreferences);
    const preferences = parsedPreferences.ok ? parsedPreferences.value : undefined;
    if (!parsedPreferences.ok || (preferences !== undefined && (!preferences || typeof preferences !== 'object' || Array.isArray(preferences)))) {
      malformed.push('preferences');
    }

    const parsedTombstones = parseJson(values.get(storageKeys.tombstones));
    const tombstoneEntries: { key: string; value: unknown }[] = [];
    if (!parsedTombstones.ok || (parsedTombstones.value !== undefined && (!parsedTombstones.value || typeof parsedTombstones.value !== 'object' || Array.isArray(parsedTombstones.value)))) {
      malformed.push('tombstones');
    } else if (parsedTombstones.value && typeof parsedTombstones.value === 'object') {
      for (const [key, value] of Object.entries(parsedTombstones.value)) tombstoneEntries.push({ key, value });
    }

    if (malformed.length) issues.push(`Profile ${rawProfileId} has malformed fields: ${malformed.join(', ')}`);
    profiles.push({
      rawProfileId,
      name: typeof definition.name === 'string' ? definition.name : '',
      storageKeys,
      counts: { items: items.length, favoriteActors: favoriteActors.length, tombstones: tombstoneEntries.length },
      keys: {
        items: items.map((entry) => entry.key).sort(),
        favoriteActors: favoriteActors.map((entry) => entry.key).sort(),
        tombstones: tombstoneEntries.map((entry) => entry.key).sort(),
      },
      preferences,
      theme: null,
      malformed,
    });
  }

  const profileMirrorStore = snapshot.indexedDb.stores.find((store) =>
    store.databaseName === 'cinetrack-profile-db' && store.storeName === 'ct_profile'
  );
  for (const profile of profiles) {
    const mirrorValue = profileMirrorStore?.entries.find((entry) => entry.key === `profile:${profile.rawProfileId}`)?.value;
    if (mirrorValue && typeof mirrorValue === 'object' && !Array.isArray(mirrorValue)) {
      const theme = (mirrorValue as Record<string, unknown>).theme;
      if (theme !== undefined && typeof theme !== 'string') {
        issues.push(`Profile ${profile.rawProfileId} has invalid IndexedDB theme metadata`);
      } else if (typeof theme === 'string' && theme.trim()) {
        profile.theme = theme;
      }
    }
  }

  classified.add(ACTIVE_PROFILE_KEY);
  classified.add(CINEMA_KUNYE_KEY);
  // Older browser builds persisted the active identity under cinetrack.profile.v1.
  // Prefer the current key, then safely fall back to that legacy scalar only.
  const activeProfileId = values.get(ACTIVE_PROFILE_KEY)?.trim() || values.get('cinetrack.profile.v1')?.trim() || null;
  const cinemaParsed = parseJson(values.get(CINEMA_KUNYE_KEY));
  let cinemaKunyeCount = 0;
  if (!cinemaParsed.ok) {
    issues.push(`Malformed JSON in ${CINEMA_KUNYE_KEY}`);
  } else if (cinemaParsed.value !== undefined) {
    const document = cinemaParsed.value as Record<string, unknown> | null;
    const entries = document && typeof document === 'object' && !Array.isArray(document)
      ? (document as Record<string, unknown>).entries : undefined;
    if (!entries || typeof entries !== 'object' || Array.isArray(entries)) {
      issues.push(`${CINEMA_KUNYE_KEY}.entries is not an object`);
    } else {
      cinemaKunyeCount = Object.keys(entries as Record<string, unknown>).length;
    }
  }
  const unclassifiedLocalStorageKeys = [...values.keys()].filter((key) => !classified.has(key)).sort();
  const indexedDbStores = snapshot.indexedDb.stores.map((store) => ({
    databaseName: store.databaseName,
    storeName: store.storeName,
    entryCount: store.keyCount,
  }));
  return {
    profileDefinitionCount: rawProfiles.length,
    activeProfileId,
    cinemaKunyeCount,
    profiles,
    unclassifiedLocalStorageKeys,
    indexedDbStores,
    issues,
  };
}

/**
 * Compares the known localStorage profile records to a full v4 Room backup
 * document. No normalization, writes, imports, or deletion occur here.
 * Unmatched raw IDs are explicitly left unresolved instead of guessed.
 */
export function compareLegacySnapshotToRoomDocument(
  snapshot: LegacyBrowserSnapshot,
  roomDocumentJson: string,
): LegacyRoomComparison {
  const inventory = inspectLegacyBrowserSnapshot(snapshot);
  let roomDocument: unknown;
  try {
    roomDocument = JSON.parse(roomDocumentJson) as unknown;
  } catch {
    throw new Error('Room snapshot is not valid JSON.');
  }
  if (!roomDocument || typeof roomDocument !== 'object' || Array.isArray(roomDocument)) {
    throw new Error('Room snapshot root must be an object.');
  }
  const root = roomDocument as Record<string, unknown>;
  if (root.version !== 4 || !Array.isArray(root.profiles)) {
    throw new Error('Room comparison requires a full version 4 backup document.');
  }

  const roomProfiles = root.profiles.map((profile, index) => {
    if (!profile || typeof profile !== 'object' || Array.isArray(profile) || typeof (profile as Record<string, unknown>).id !== 'string') {
      throw new Error(`Room snapshot profile at index ${index} is invalid.`);
    }
    return profile as Record<string, unknown>;
  });
  const roomIds = roomProfiles.map((profile) => profile.id as string);
  if (new Set(roomIds).size !== roomIds.length) throw new Error('Room snapshot contains duplicate profile IDs.');
  const roomById = new Map(roomProfiles.map((profile) => [profile.id as string, profile]));
  const matchedRoomIds = new Set<string>();

  const activeSource = inventory.profiles.find((profile) => profile.rawProfileId === inventory.activeProfileId);
  const sourceProfiles = activeSource ? [activeSource] : [];
  const secondaryProfiles = inventory.profiles.filter((profile) => profile.rawProfileId !== inventory.activeProfileId);
  const hasMeaningfulValue = (value: unknown): boolean => {
    if (value == null || value === false || value === 0) return false;
    if (typeof value === 'string') return value.trim().length > 0;
    if (Array.isArray(value)) return value.some(hasMeaningfulValue);
    if (typeof value === 'object') return Object.values(value as Record<string, unknown>).some(hasMeaningfulValue);
    return value === true;
  };
  const ignoredEmptyProfileIds = secondaryProfiles
    .filter((profile) =>
      profile.counts.items === 0 &&
      profile.counts.favoriteActors === 0 &&
      profile.counts.tombstones === 0 &&
      !hasMeaningfulValue(profile.preferences) &&
      !hasMeaningfulValue(profile.theme)
    )
    .map((profile) => profile.rawProfileId)
    .sort();
  const populatedSecondaryProfiles = secondaryProfiles.filter(
    (profile) => !ignoredEmptyProfileIds.includes(profile.rawProfileId),
  );
  const profiles = sourceProfiles.map((source) => {
    const sourceItems = valuesForProfile(snapshot, source.storageKeys.items, 'items');
    const sourceActors = valuesForProfile(snapshot, source.storageKeys.favoriteActors, 'favoriteActors');
    const sourceTombstones = valuesForProfile(snapshot, source.storageKeys.tombstones, 'tombstones');
    const roomProfile = roomById.get(source.rawProfileId);
    if (!roomProfile) {
      const hasNormalizedCandidate = roomProfiles.some((profile) =>
        String(profile.id).trim().toLowerCase() === source.rawProfileId.trim().toLowerCase()
      );
      return {
        rawProfileId: source.rawProfileId,
        roomProfileId: null,
        status: hasNormalizedCandidate ? 'unresolved-id-mapping' as const : 'missing-in-room' as const,
        items: makeCategory(sourceItems, []),
        favoriteActors: makeCategory(sourceActors, []),
        tombstones: makeCategory(sourceTombstones, []),
        preferencesMatch: null,
        themeMatch: null,
      };
    }
    matchedRoomIds.add(source.rawProfileId);
    const roomItems = Array.isArray(roomProfile.items) ? roomProfile.items : [];
    const roomActors = Array.isArray(roomProfile.favoriteActors) ? roomProfile.favoriteActors : [];
    const roomDeleted = roomProfile.deleted_keys && typeof roomProfile.deleted_keys === 'object' && !Array.isArray(roomProfile.deleted_keys)
      ? Object.entries(roomProfile.deleted_keys as Record<string, unknown>).map(([key, value]) => ({ key, value }))
      : [];
    return {
      rawProfileId: source.rawProfileId,
      roomProfileId: String(roomProfile.id),
      status: 'matched' as const,
      items: makeCategory(sourceItems, roomItems.flatMap((value) => {
        const key = recordKey('items', value);
        return key === null ? [] : [{ key, value }];
      })),
      favoriteActors: makeCategory(sourceActors, roomActors.flatMap((value) => {
        const key = recordKey('favoriteActors', value);
        return key === null ? [] : [{ key, value }];
      })),
      tombstones: makeCategory(sourceTombstones, roomDeleted),
      preferencesMatch: (() => {
        const roomPreferences = roomProfile.preferences && typeof roomProfile.preferences === 'object' && !Array.isArray(roomProfile.preferences)
          ? { ...(roomProfile.preferences as Record<string, unknown>) } : roomProfile.preferences;
        if (roomPreferences && typeof roomPreferences === 'object' && !Array.isArray(roomPreferences)) {
          delete (roomPreferences as Record<string, unknown>).theme;
        }
        return canonicalJson(source.preferences) === canonicalJson(roomPreferences);
      })(),
      themeMatch: (() => {
        const roomPreferences = roomProfile.preferences && typeof roomProfile.preferences === 'object' && !Array.isArray(roomProfile.preferences)
          ? roomProfile.preferences as Record<string, unknown> : {};
        const roomTheme = typeof roomPreferences.theme === 'string' ? roomPreferences.theme : null;
        return source.theme === roomTheme;
      })(),
    };
  });

  const sourceCinema = readCinemaKunye(snapshot);
  const roomCinemaDoc = root.cinemaKunye && typeof root.cinemaKunye === 'object' && !Array.isArray(root.cinemaKunye)
    ? root.cinemaKunye as Record<string, unknown> : {};
  const roomCinemaEntries = roomCinemaDoc.entries && typeof roomCinemaDoc.entries === 'object' && !Array.isArray(roomCinemaDoc.entries)
    ? Object.entries(roomCinemaDoc.entries as Record<string, unknown>).map(([key, value]) => ({ key, value })) : [];
  const roomActiveProfileId = typeof root.activeProfileId === 'string' ? root.activeProfileId : null;
  const sourceActiveProfileId = inventory.activeProfileId;
  const activeProfile = sourceActiveProfileId
    ? roomById.has(sourceActiveProfileId) ? 'matched' as const
      : roomProfiles.some((profile) => String(profile.id).trim().toLowerCase() === sourceActiveProfileId.trim().toLowerCase())
        ? 'unresolved-id-mapping' as const : 'missing-in-room' as const
    : 'unknown' as const;

  return {
    sourceProfileCount: sourceProfiles.length,
    sourceDefinitionCount: inventory.profiles.length,
    ignoredEmptyProfileIds,
    roomProfileCount: roomProfiles.length,
    profiles,
    roomOnlyProfileIds: roomProfiles.map((profile) => String(profile.id)).filter((id) => !matchedRoomIds.has(id)).sort(),
    sourceActiveProfileId,
    roomActiveProfileId,
    activeProfileStatus: activeProfile,
    cinemaKunye: makeCategory(sourceCinema, roomCinemaEntries),
    inventoryIssues: [
      ...inventory.issues,
      ...populatedSecondaryProfiles.map((profile) =>
        `Inactive profile ${profile.rawProfileId} contains data and cannot be omitted from a single-profile migration.`,
      ),
    ],
    migrationReady: false,
  };
}

function readCinemaKunye(snapshot: LegacyBrowserSnapshot): { key: string; value: unknown }[] {
  const raw = snapshot.localStorage.entries.find((entry) => entry.key === CINEMA_KUNYE_KEY)?.value;
  if (raw === undefined) return [];
  let parsed: unknown;
  try { parsed = JSON.parse(raw) as unknown; } catch { return []; }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return [];
  const entries = (parsed as Record<string, unknown>).entries;
  if (!entries || typeof entries !== 'object' || Array.isArray(entries)) return [];
  return Object.entries(entries as Record<string, unknown>).map(([key, value]) => ({ key, value }));
}

function valuesForProfile(
  snapshot: LegacyBrowserSnapshot,
  storageKey: string,
  kind: LegacyRecordKind,
): { key: string; value: unknown }[] {
  const raw = snapshot.localStorage.entries.find((entry) => entry.key === storageKey)?.value;
  if (raw === undefined) return [];
  let parsed: unknown;
  try {
    parsed = JSON.parse(raw) as unknown;
  } catch {
    return [];
  }
  if (kind === 'tombstones') {
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed)
      ? Object.entries(parsed as Record<string, unknown>).map(([key, value]) => ({ key, value }))
      : [];
  }
  if (!Array.isArray(parsed)) return [];
  return parsed.flatMap((value) => {
    const key = recordKey(kind, value);
    return key === null ? [] : [{ key, value }];
  });
}
