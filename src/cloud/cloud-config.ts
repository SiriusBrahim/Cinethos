/**
 * Aşama 7.1 — Bulut yapılandırması (derleme zamanı ortam değişkenleri).
 *
 * Bulut adresi ve **public anon** anahtarı istemci paketine derleme anında
 * gömülür; bunlar gizli değildir (RLS ile korunur). Servis rolü anahtarı
 * hiçbir koşulda burada okunmaz — `SupabaseCloudGateway` yapıcısı da onu
 * reddeder.
 *
 * Yapılandırma yoksa arayüz "bulut yapılandırılmadı" durumunu gösterir ve
 * hiçbir istek göndermez; eksik değişkenler varsayılmaz.
 */

export const CLOUD_URL_ENV = 'VITE_CLOUD_URL';
export const CLOUD_ANON_KEY_ENV = 'VITE_CLOUD_ANON_KEY';

export interface CloudConfig {
  readonly url: string;
  readonly anonKey: string;
}

export type CloudConfigResult =
  | { readonly ok: true; readonly config: CloudConfig }
  | { readonly ok: false; readonly missing: readonly string[]; readonly hint: string };

const LOCAL_HOSTS = new Set(['localhost', '127.0.0.1', '[::1]']);

function readEnvString(env: Record<string, unknown>, name: string): string {
  const value = env[name];
  return typeof value === 'string' ? value.trim() : '';
}

/**
 * Ortam değişkenlerini doğrular. Eksik/geçersiz değerlerde hangi değişkenin
 * gerektiği açıkça döner (anahtarın kendisi asla loglanmaz).
 */
export function readCloudConfig(
  env: Record<string, unknown> | null | undefined
): CloudConfigResult {
  const source = env ?? {};
  const url = readEnvString(source, CLOUD_URL_ENV);
  const anonKey = readEnvString(source, CLOUD_ANON_KEY_ENV);
  const missing: string[] = [];

  if (!url) missing.push(CLOUD_URL_ENV);
  if (!anonKey) missing.push(CLOUD_ANON_KEY_ENV);
  if (missing.length > 0) {
    return {
      ok: false,
      missing,
      hint: `Bulut bağlantısı için ${missing.join(' ve ')} tanımlanmalı (değerler derleme zamanında okunur).`,
    };
  }

  let parsed: URL;
  try {
    parsed = new URL(url);
  } catch {
    return {
      ok: false,
      missing: [CLOUD_URL_ENV],
      hint: `${CLOUD_URL_ENV} geçerli bir URL değil.`,
    };
  }
  if (parsed.protocol !== 'https:' && !LOCAL_HOSTS.has(parsed.hostname)) {
    return {
      ok: false,
      missing: [CLOUD_URL_ENV],
      hint: `${CLOUD_URL_ENV} HTTPS olmalıdır (yerel geliştirme hariç).`,
    };
  }

  return { ok: true, config: { url: parsed.origin, anonKey } };
}

/** Vite `import.meta.env` üzerinden yapılandırmayı okur. */
export function resolveCloudConfig(): CloudConfigResult {
  const meta = import.meta as unknown as { env?: Record<string, unknown> };
  return readCloudConfig(meta?.env ?? {});
}

/** CSP `connect-src` için bulut origin'i (sunucu tarafı ayarıyla aynı olmalı). */
export function cloudConnectOrigin(result: CloudConfigResult): string | null {
  return result.ok ? result.config.url : null;
}
