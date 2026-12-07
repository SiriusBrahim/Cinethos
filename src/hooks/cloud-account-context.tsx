/**
 * Aşama 7.2 — Bulut hesabı durumunun uygulama kökünde tutulması.
 *
 * Senkronizasyon yalnızca Profil penceresi açıkken çalışmamalıdır: kullanıcı
 * listesini değiştirdiğinde pencere kapalı olsa bile otomatik tur başlamalı.
 * Bu yüzden kanca kökte bir kez çalışır, panel aynı durumu okur.
 */

import React, { createContext, useContext } from 'react';
import type { DataDocument, Profile } from '../core/media/types.ts';
import { useCloudAccount, type CloudAccountApi } from './useCloudAccount.ts';

const CloudAccountContext = createContext<CloudAccountApi | null>(null);

export interface CloudAccountProviderProps {
  readonly profiles: readonly Profile[];
  readonly activeProfileId: string;
  readonly onDocument: (document: DataDocument) => void;
  readonly children: React.ReactNode;
}

export const CloudAccountProvider: React.FC<CloudAccountProviderProps> = ({
  profiles,
  activeProfileId,
  onDocument,
  children,
}) => {
  const cloud = useCloudAccount({ profiles, activeProfileId, onDocument });
  return <CloudAccountContext.Provider value={cloud}>{children}</CloudAccountContext.Provider>;
};

/** Panel ve diğer tüketiciler için; sağlayıcı yoksa açık hata verir. */
export function useCloudAccountContext(): CloudAccountApi {
  const value = useContext(CloudAccountContext);
  if (!value) {
    throw new Error('useCloudAccountContext yalnızca CloudAccountProvider içinde kullanılabilir.');
  }
  return value;
}
