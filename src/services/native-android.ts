import { Capacitor, registerPlugin } from '@capacitor/core';
export interface NativeBridgeSuccess<T> { readonly contractVersion: 1; readonly requestId: string | null; readonly ok: true; readonly data: T }
export interface NativeBridgeFailure { readonly contractVersion: 1; readonly requestId: string | null; readonly ok: false; readonly error: { readonly code: string; readonly message: string; readonly retryable: boolean } }
export type NativeBridgeResponse<T> = NativeBridgeSuccess<T> | NativeBridgeFailure;
export interface CinethosNativeCapabilities { readonly bridgeVersion: 1; readonly platform: 'android'; readonly databaseReady: boolean; readonly databaseSchemaVersion: number; readonly tmdbConfigured: boolean; readonly features: readonly string[] }
export interface NativeDocumentSnapshot { readonly bridgeVersion: 1; readonly json: string; readonly profileCount: number; readonly itemCount: number }
export interface NativeBackupConflict {
  readonly profileId: string;
  readonly mediaKey: string;
  readonly localUpdatedAt: string | null;
  readonly tombstoneDeletedAt: string;
}
export interface NativeBackupPreview {
  readonly bridgeVersion: 1;
  readonly fileName: string;
  readonly version: number;
  readonly activeProfileId: string;
  readonly exportedAt: string;
  readonly profileCount: number;
  readonly itemCount: number;
  readonly favoriteActorCount: number;
  readonly tombstoneCount: number;
  readonly cinemaKunyeCount: number;
  readonly currentProfileCount: number;
  readonly currentItemCount: number;
  readonly currentCinemaKunyeCount: number;
  readonly added: number;
  readonly updated: number;
  readonly unchanged: number;
  readonly removed: number;
  readonly mode: 'MERGE' | 'REPLACE_ALL';
  readonly conflicts: readonly NativeBackupConflict[];
}
export interface NativeBackupImportResult {
  readonly bridgeVersion: 1;
  readonly mode: 'MERGE' | 'REPLACE_ALL';
  readonly profileCount: number;
  readonly itemCount: number;
  readonly favoriteActorCount: number;
  readonly tombstoneCount: number;
  readonly cinemaKunyeCount: number;
  readonly activeProfileId: string;
}
interface CinethosNativePlugin {
  getCapabilities(options: { requestId: string }): Promise<NativeBridgeResponse<CinethosNativeCapabilities>>;
  fetchTmdb(options: { requestId: string; path: string; paramsJson: string }): Promise<NativeBridgeResponse<{ json: string; source: 'live' }>>;
  exportDocument(options: { requestId: string }): Promise<NativeBridgeResponse<NativeDocumentSnapshot>>;
  inspectBackupDocument(options: { requestId: string; content: string; fileName: string; mode: 'MERGE' | 'REPLACE_ALL' }): Promise<NativeBridgeResponse<NativeBackupPreview>>;
  importBackupDocument(options: { requestId: string; content: string; fileName: string; mode: 'MERGE' | 'REPLACE_ALL'; confirmed: boolean }): Promise<NativeBridgeResponse<NativeBackupImportResult>>;
  saveTextFile(options: { requestId: string; fileName: string; mimeType: string; content: string }): Promise<NativeBridgeResponse<{ fileName: string; savedLocation: string; byteLength: number }>>;
}
const NativeBridge = registerPlugin<CinethosNativePlugin>('CinethosNative');
export const NATIVE_BRIDGE_CONTRACT_VERSION = 1 as const;
export class NativeBridgeError extends Error {
  readonly code: string;
  readonly retryable: boolean;
  constructor(error: NativeBridgeFailure['error']) { super(error.message); this.name = 'NativeBridgeError'; this.code = error.code; this.retryable = error.retryable; }
}
export function isNativeAndroid(): boolean { return Capacitor.isNativePlatform() && Capacitor.getPlatform() === 'android'; }
export function unwrapNativeResponse<T>(response: NativeBridgeResponse<T>, expectedRequestId: string): T {
  if (!response || typeof response !== 'object') throw new Error('Android köprü yanıtı geçersiz.');
  if (response.contractVersion !== NATIVE_BRIDGE_CONTRACT_VERSION) throw new Error('Desteklenmeyen Cinethos Android köprü sözleşmesi.');
  if (response.requestId !== expectedRequestId) throw new Error('Android köprü yanıt kimliği eşleşmiyor.');
  if (response.ok === false) {
    if (!response.error || typeof response.error.code !== 'string' || typeof response.error.message !== 'string' || typeof response.error.retryable !== 'boolean') throw new Error('Android köprü hata nesnesi geçersiz.');
    throw new NativeBridgeError(response.error);
  }
  if (response.ok !== true || !('data' in response)) throw new Error('Android köprü yanıt zarfı geçersiz.');
  return response.data;
}
let requestSequence = 0;
function createRequestId(): string { requestSequence = (requestSequence + 1) % Number.MAX_SAFE_INTEGER; return `ct-${Date.now().toString(36)}-${requestSequence.toString(36)}`; }
/** Direct live TMDB request through the native Android client (no local Node server required). */
export async function fetchNativeTmdb(
  path: string,
  params: Record<string, string> = {},
): Promise<unknown> {
  if (!isNativeAndroid()) throw new Error('Yerel TMDB köprüsü yalnızca Android uygulamasında kullanılabilir.');
  if (!path || path.length > 200 || !/^[A-Za-z0-9_/-]+$/.test(path.startsWith('/') ? path.slice(1) : path)) {
    throw new Error('TMDB isteği geçersiz.');
  }
  const requestId = createRequestId();
  const value = unwrapNativeResponse(
    await NativeBridge.fetchTmdb({ requestId, path, paramsJson: JSON.stringify(params) }),
    requestId,
  );
  if (value.source !== 'live' || typeof value.json !== 'string') {
    throw new Error('Android TMDB yanıtı şema doğrulamasından geçemedi.');
  }
  try {
    return JSON.parse(value.json) as unknown;
  } catch {
    throw new Error('TMDB yanıtı geçerli JSON değil.');
  }
}

export async function getNativeCapabilities(): Promise<CinethosNativeCapabilities | null> {
  if (!isNativeAndroid()) return null;
  const requestId = createRequestId();
  const value = unwrapNativeResponse(await NativeBridge.getCapabilities({ requestId }), requestId);
  if (value.bridgeVersion !== NATIVE_BRIDGE_CONTRACT_VERSION || value.platform !== 'android' || typeof value.databaseReady !== 'boolean' || !Number.isInteger(value.databaseSchemaVersion) || value.databaseSchemaVersion < 1 || typeof value.tmdbConfigured !== 'boolean' || !Array.isArray(value.features) || !value.features.every((x) => typeof x === 'string')) throw new Error('Android yetenek yanıtı şema doğrulamasından geçemedi.');
  return value;
}
export async function saveNativeTextFile(input: { fileName: string; mimeType: 'application/json'; content: string }): Promise<{ fileName: string; savedLocation: string; byteLength: number }> {
  if (!isNativeAndroid()) throw new Error('Yerel dosya kaydetme bu platformda kullanılamaz.');
  if (!/^[A-Za-z0-9._-]{1,120}$/.test(input.fileName) || input.fileName.startsWith('.') || input.mimeType !== 'application/json' || typeof input.content !== 'string' || input.content.length === 0) {
    throw new Error('Dosya kaydetme isteği geçersiz.');
  }
  const requestId = createRequestId();
  const result = unwrapNativeResponse(await NativeBridge.saveTextFile({ ...input, requestId }), requestId);
  if (result.fileName !== input.fileName || typeof result.savedLocation !== 'string' || result.savedLocation.length === 0 || !Number.isInteger(result.byteLength) || result.byteLength <= 0) {
    throw new Error('Android dosya kaydetme yanıtı geçersiz.');
  }
  return result;
}

/** Read-only snapshot; never imports, overwrites, or deletes data. */
export async function exportNativeDocument(): Promise<NativeDocumentSnapshot> {
  if (!isNativeAndroid()) throw new Error('Yerel Android veri köprüsü bu platformda kullanılamaz.');
  const requestId = createRequestId();
  const value = unwrapNativeResponse(await NativeBridge.exportDocument({ requestId }), requestId);
  if (value.bridgeVersion !== NATIVE_BRIDGE_CONTRACT_VERSION || typeof value.json !== 'string' || !Number.isInteger(value.profileCount) || value.profileCount < 0 || !Number.isInteger(value.itemCount) || value.itemCount < 0) throw new Error('Android veri anlık görüntüsü şema doğrulamasından geçemedi.');
  return value;
}

function validateNativeBackupInput(input: { content: string; fileName: string; mode: 'MERGE' | 'REPLACE_ALL' }): void {
  if (!isNativeAndroid()) throw new Error('Room yedek aktarımı yalnızca yerel Android uygulamasında kullanılabilir.');
  if (
    typeof input.content !== 'string' ||
    input.content.length === 0 ||
    new TextEncoder().encode(input.content).byteLength > 24 * 1024 * 1024 ||
    !/^[A-Za-z0-9._-]{1,120}$/.test(input.fileName) ||
    input.fileName.startsWith('.') ||
    (input.mode !== 'MERGE' && input.mode !== 'REPLACE_ALL')
  ) {
    throw new Error('Room yedek aktarım isteği geçersiz.');
  }
}

export async function inspectNativeBackupDocument(input: {
  content: string;
  fileName: string;
  mode: 'MERGE' | 'REPLACE_ALL';
}): Promise<NativeBackupPreview> {
  validateNativeBackupInput(input);
  const requestId = createRequestId();
  const value = unwrapNativeResponse(
    await NativeBridge.inspectBackupDocument({ ...input, requestId }),
    requestId,
  );
  if (
    value.bridgeVersion !== NATIVE_BRIDGE_CONTRACT_VERSION ||
    value.fileName !== input.fileName ||
    !Number.isInteger(value.version) ||
    typeof value.activeProfileId !== 'string' ||
    !Number.isInteger(value.profileCount) ||
    !Number.isInteger(value.itemCount) ||
    !Number.isInteger(value.favoriteActorCount) ||
    !Number.isInteger(value.tombstoneCount) ||
    !Number.isInteger(value.cinemaKunyeCount) ||
    !Number.isInteger(value.currentProfileCount) ||
    !Number.isInteger(value.currentItemCount) ||
    !Number.isInteger(value.currentCinemaKunyeCount) ||
    !Number.isInteger(value.added) ||
    !Number.isInteger(value.updated) ||
    !Number.isInteger(value.unchanged) ||
    !Number.isInteger(value.removed) ||
    value.mode !== input.mode ||
    !Array.isArray(value.conflicts)
  ) {
    throw new Error('Android yedek önizlemesi şema doğrulamasından geçemedi.');
  }
  return value;
}

export async function importNativeBackupDocument(input: {
  content: string;
  fileName: string;
  mode: 'MERGE' | 'REPLACE_ALL';
  confirmed: boolean;
}): Promise<NativeBackupImportResult> {
  validateNativeBackupInput(input);
  if (input.confirmed !== true) throw new Error('Room verisini değiştirmek için açık onay gerekli.');
  const requestId = createRequestId();
  const value = unwrapNativeResponse(
    await NativeBridge.importBackupDocument({ ...input, requestId }),
    requestId,
  );
  if (
    value.bridgeVersion !== NATIVE_BRIDGE_CONTRACT_VERSION ||
    value.mode !== input.mode ||
    !Number.isInteger(value.profileCount) ||
    !Number.isInteger(value.itemCount) ||
    !Number.isInteger(value.favoriteActorCount) ||
    !Number.isInteger(value.tombstoneCount) ||
    !Number.isInteger(value.cinemaKunyeCount) ||
    typeof value.activeProfileId !== 'string'
  ) {
    throw new Error('Android yedek aktarım yanıtı şema doğrulamasından geçemedi.');
  }
  return value;
}
