/**
 * Android açılış hidrasyonu.
 *
 * Kullanıcı verisinin tek kalıcı kaynağı Room'dur. Hydration tamamlanmadan
 * uygulama yazımlara başlamamalıdır: çağıran bu fonksiyonu `roomHydrated`
 * işaretini açmadan önce `await` eder. Herhangi bir grup okunamazsa hata
 * yukarı fırlar ve yazımlar kapalı kalır. Bu modül Browser Storage'a dokunmaz.
 */

import { isNativeAndroid } from './native-android.ts';
import { loadSeriesIndexIdb, loadStockIdb, loadSurfacedEntries } from './storage-idb.ts';
import { hydrateCandidatePoolsIdb, hydrateDiscoveryHistoryIdb } from './discovery-storage.ts';
import { hydrateAndroidOfflineQueue } from './offline-queue.ts';
import { hydrateCinemaKunyeFromRoom } from '../hooks/useCinemaKunye.ts';
import { hydrateThemeFromRoom } from '../utils/theme.ts';
import { loadSkipLogIdb } from './client-depots.ts';
import { loadUiPrefsIdb } from './client-depots.ts';

export interface AndroidRoomHydrationReport {
  profileId: string;
}

export async function hydrateAndroidRoomStores(
  profileId: string,
): Promise<AndroidRoomHydrationReport> {
  if (!isNativeAndroid()) return { profileId };
  if (!profileId || !profileId.trim()) throw new Error('Android Room hidrasyonu için profil kimliği gerekli.');

  // Global gruplar.
  await hydrateThemeFromRoom();
  await loadSurfacedEntries();
  await loadSeriesIndexIdb();
  await loadStockIdb();
  await hydrateAndroidOfflineQueue();
  await hydrateCinemaKunyeFromRoom();

  // Profil kapsamlı gruplar. Aday havuzu zevk haritasına bağlı olduğu için
  // zevk haritası önce yüklenir.
  await loadSkipLogIdb(profileId);
  await loadUiPrefsIdb(profileId);
  await hydrateDiscoveryHistoryIdb(profileId);
  await hydrateCandidatePoolsIdb(profileId);

  return { profileId };
}
