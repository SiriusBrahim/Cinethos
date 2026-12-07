import type { CapacitorConfig } from '@capacitor/cli';

/**
 * Aşama 7 — Android (Capacitor) yapılandırması.
 *
 * `webDir: 'dist'` Vite üretim çıktısını APK içine paketler; uygulama
 * çevrimdışı açılır ve yerel veri (IndexedDB + sunucu veri dosyası) korunur.
 *
 * Ağırlıklı özellikler (TMDB aramaları, bulut senkronizasyonu) bir sunucu
 * origin'i gerektirir. Derleme sırasında `VITE_API_ORIGIN` verilirse istemci
 * `/api/...` isteklerini o adrese yönlendirir (bkz. src/services/api-client.ts).
 */
const config: CapacitorConfig = {
  appId: 'app.cinethos.mobile',
  appName: 'Cinethos',
  webDir: 'dist',
  backgroundColor: '#0a0b0e',
  android: {
    // https şeması: güvenli bağlam (service worker, IndexedDB, Web Crypto).
    allowMixedContent: false,
  },
  server: {
    androidScheme: 'https',
  },
  plugins: {
    SplashScreen: {
      launchShowDuration: 600,
      backgroundColor: '#0a0b0e',
      showSpinner: false,
    },
  },
};

export default config;
