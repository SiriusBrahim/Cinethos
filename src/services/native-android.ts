import { Capacitor, registerPlugin } from '@capacitor/core';

/**
 * Typed, versioned boundary to the Android Kotlin services.
 *
 * Browser/PWA builds continue using the existing browser adapters. Callers
 * must explicitly check isNativeAndroid() before invoking a native method.
 */
export interface CinethosNativeCapabilities {
  readonly bridgeVersion: number;
  readonly platform: 'android';
  readonly databaseReady: boolean;
  readonly tmdbConfigured: boolean;
  readonly features: string[];
}

export interface NativeDocumentSnapshot {
  readonly bridgeVersion: number;
  readonly json: string;
  readonly profileCount: number;
  readonly itemCount: number;
}

interface CinethosNativePlugin {
  getCapabilities(): Promise<CinethosNativeCapabilities>;
  exportDocument(): Promise<NativeDocumentSnapshot>;
}

const NativeBridge = registerPlugin<CinethosNativePlugin>('CinethosNative');

export function isNativeAndroid(): boolean {
  return Capacitor.isNativePlatform() && Capacitor.getPlatform() === 'android';
}

export async function getNativeCapabilities(): Promise<CinethosNativeCapabilities | null> {
  if (!isNativeAndroid()) return null;
  const capabilities = await NativeBridge.getCapabilities();
  if (capabilities.bridgeVersion !== 1 || capabilities.platform !== 'android') {
    throw new Error('Desteklenmeyen Cinethos Android köprü sürümü.');
  }
  return capabilities;
}

/**
 * Read-only during the initial migration phase. This returns the canonical
 * web-compatible v4 document; it does not import, overwrite or delete data.
 */
export async function exportNativeDocument(): Promise<NativeDocumentSnapshot> {
  if (!isNativeAndroid()) {
    throw new Error('Yerel Android veri köprüsü bu platformda kullanılamaz.');
  }
  const snapshot = await NativeBridge.exportDocument();
  if (snapshot.bridgeVersion !== 1 || typeof snapshot.json !== 'string') {
    throw new Error('Android veri anlık görüntüsü geçersiz.');
  }
  return snapshot;
}
