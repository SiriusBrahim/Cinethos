import {
  isNativeAndroid,
  readNativeStage3Records,
  writeNativeStage3Records,
  type Stage3Group,
} from './native-android.ts';

export interface Stage3Record<T = unknown> {
  key: string;
  payload: T;
}

/** Aynı grup/kapsam yazma ve silmelerini sıraya alır; eşzamanlı çağrılar birbirini ezmez. */
const scopeChains = new Map<string, Promise<unknown>>();

export async function serializeStage3Scope<T>(
  group: Stage3Group,
  scopeId: string,
  task: () => Promise<T>,
): Promise<T> {
  const chainKey = `${group}\u0000${scopeId}`;
  const previous = scopeChains.get(chainKey) ?? Promise.resolve();
  const run = previous.then(task, task);
  scopeChains.set(
    chainKey,
    run.then(
      () => undefined,
      () => undefined,
    ),
  );
  return run;
}

function browserStorage(): Storage {
  if (typeof localStorage === 'undefined') throw new Error('Browser Storage is unavailable.');
  return localStorage;
}

/**
 * Shared persistence facade. Android is fail-closed: a bridge/Room error is
 * propagated and never falls through to localStorage. Web/PWA keeps its own
 * Browser Storage adapter. The five protected stores are not imported here.
 */
export const stage3Persistence = {
  async read<T = unknown>(
    group: Stage3Group,
    scopeId: string,
    options?: { includeMissingProfile?: boolean },
  ): Promise<Stage3Record<T>[]> {
    if (isNativeAndroid()) {
      const result = await readNativeStage3Records(group, scopeId, options);
      const parsed: unknown = JSON.parse(result.recordsJson);
      if (!Array.isArray(parsed)) throw new Error('Stored persistence records are corrupt.');
      return parsed.map((row: unknown) => {
        if (!row || typeof row !== 'object' || !('key' in row) || !('payloadJson' in row) ||
            typeof row.key !== 'string' || typeof row.payloadJson !== 'string') {
          throw new Error('Stored persistence record is corrupt.');
        }
        return { key: row.key, payload: JSON.parse(row.payloadJson) as T };
      });
    }
    const raw = browserStorage().getItem(storageKey(group, scopeId));
    if (raw === null) return [];
    const parsed: unknown = JSON.parse(raw);
    if (!Array.isArray(parsed)) throw new Error('Stored persistence records are corrupt.');
    return parsed as Stage3Record<T>[];
  },

  async write<T = unknown>(group: Stage3Group, scopeId: string, records: readonly Stage3Record<T>[], requestId?: string): Promise<void> {
    if (!Array.isArray(records) || records.length > 5000) throw new Error('Persistence record limit exceeded.');
    const keys = new Set<string>();
    for (const record of records) {
      if (!record || typeof record.key !== 'string' || !record.key.trim() || record.key.length > 240 || keys.has(record.key)) {
        throw new Error('Persistence record key is invalid or duplicated.');
      }
      keys.add(record.key);
      const payload = JSON.stringify(record.payload);
      if (typeof payload !== 'string' || payload.length > 500_000) throw new Error('Persistence payload is invalid or too large.');
    }
    if (isNativeAndroid()) {
      await serializeStage3Scope(group, scopeId, () =>
        writeNativeStage3Records(group, scopeId, records, requestId),
      );
      return;
    }
    browserStorage().setItem(storageKey(group, scopeId), JSON.stringify(records));
  },
};

function storageKey(group: Stage3Group, scopeId: string): string {
  return `cinethos.stage3.${group}.${encodeURIComponent(scopeId)}.v1`;
}
