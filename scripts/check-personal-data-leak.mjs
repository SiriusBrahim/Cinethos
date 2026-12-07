#!/usr/bin/env node
/**
 * Aşama 7 / B-32 — Genel depoda kişisel veri ve gizli anahtar sızıntısı kapısı.
 *
 * Amaç: genel GitHub deposunun kullanıcı verisi paylaşımı anlamına gelmediğini
 * CI'da kanıtlamak. Depo görünürlüğü ile kişisel veri paylaşımı ayrı
 * kavramlardır; bu betik yalnızca "izlenen dosyalarda kişisel veri/anahtar var
 * mı" sorusuna bakar.
 *
 * Kontroller:
 *  1. `data/` altında izlenen dosya olmamalı (gerçek kullanıcı arşivi).
 *  2. Bilinen gizli anahtar biçimleri (GitHub PAT, AWS, OpenAI, JWT) olmamalı.
 *  3. `.env` dosyaları izlenmemeli (yalnızca örnek şablonlar serbest).
 *  4. Kişisel hesap/veri deposu adı varsayılan olarak gömülü olmamalı.
 *  5. Gerçek e-posta adresleri kod ve yapılandırmada yer almamalı.
 *
 * Kullanım: node scripts/check-personal-data-leak.mjs [--json]
 * Çıkış kodu 1 ise kapı başarısızdır (CI'da iş akışını durdurur).
 */

import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';

const args = new Set(process.argv.slice(2));
const jsonOutput = args.has('--json');

const SECRET_PATTERNS = [
  { id: 'github_pat_fine_grained', re: /github_pat_[A-Za-z0-9_]{20,}/ },
  { id: 'github_pat_classic', re: /ghp_[A-Za-z0-9]{20,}/ },
  { id: 'github_oauth', re: /gho_[A-Za-z0-9]{20,}/ },
  { id: 'aws_access_key', re: /AKIA[0-9A-Z]{16}/ },
  { id: 'openai_key', re: /sk-[A-Za-z0-9]{20,}/ },
  { id: 'google_api_key', re: /AIza[0-9A-Za-z_-]{30,}/ },
  {
    id: 'jwt_token',
    re: /eyJ[A-Za-z0-9_-]{15,}\.[A-Za-z0-9_-]{15,}\.[A-Za-z0-9_-]{10,}/,
  },
  {
    id: 'assigned_secret',
    // Örn. TMDB_API_KEY=abc123... (şablon/boş değerler hariç)
    re: /(?:^|\s)(?:CINETRACK_GITHUB_PAT|TMDB_API_KEY|TVDB_API_KEY|CINETRACK_TOKEN|SUPABASE_SERVICE_ROLE_KEY)\s*=\s*[^\s#"'`]{8,}/m,
  },
];

const PERSONAL_PATTERNS = [
  {
    id: 'real_email_address',
    re: /\b[A-Za-z0-9._%+-]+@(?:gmail|hotmail|outlook|yahoo|icloud|protonmail)\.[a-z]{2,}\b/i,
  },
  {
    id: 'hardcoded_personal_data_repo',
    re: /CINETRACK_DATA_OWNER\s*=\s*(?!['"`]?\s*$)[A-Za-z0-9-]{3,}/m,
  },
];

const ALLOWED_ENV_FILES = new Set(['.env.example', '.env.sample', '.env.template']);
const SKIP_EXTENSIONS = [
  '.png',
  '.jpg',
  '.jpeg',
  '.gif',
  '.webp',
  '.ico',
  '.pdf',
  '.xlsx',
  '.sqlite',
  '.apk',
  '.woff',
  '.woff2',
  '.zip',
];

function listTrackedFiles() {
  const output = execFileSync('git', ['ls-files', '-z'], { encoding: 'utf8' });
  return output.split('\u0000').filter(Boolean);
}

function isBinaryPath(file) {
  const lower = file.toLowerCase();
  return SKIP_EXTENSIONS.some((extension) => lower.endsWith(extension));
}

const findings = [];

for (const file of listTrackedFiles()) {
  if (file.startsWith('data/')) {
    findings.push({
      file,
      rule: 'tracked_user_data',
      message: 'Gerçek kullanıcı verisi (data/) genel depoda izlenmemeli.',
    });
    continue;
  }
  const baseName = file.split('/').pop() || file;
  if (/^\.env(\.|$)/.test(baseName) && !ALLOWED_ENV_FILES.has(baseName)) {
    findings.push({
      file,
      rule: 'tracked_env_file',
      message: 'Gerçek .env dosyası izlenmemeli (yalnızca .env.example).',
    });
    continue;
  }
  if (isBinaryPath(file)) continue;

  let content;
  try {
    content = readFileSync(file, 'utf8');
  } catch {
    continue;
  }
  // Bu betiğin kendisi desen tanımları içerir; kendini taramaz.
  if (file === 'scripts/check-personal-data-leak.mjs') continue;

  const lines = content.split(/\r?\n/);
  for (let index = 0; index < lines.length; index += 1) {
    const line = lines[index];
    if (line.length > 2000) continue;
    for (const rule of [...SECRET_PATTERNS, ...PERSONAL_PATTERNS]) {
      const match = line.match(rule.re);
      if (!match) continue;
      const matchedText = match[0];
      // Örnek/şablon satırları ve belge niteliğindeki yer tutucular hariç.
      if (/\b(?:ornek|example|placeholder|xxxx+|YOUR_|BURAYA|\.\.\.)/i.test(line)) continue;
      // Test/güvenlik fixture'ları: redaksiyon ve "sızmamalı" testlerinde sahte
      // belirteçler bilinçli olarak bulunur; bunlar gizli değer değildir.
      if (/(?:leaked|fixture|synthetic|redacted|sahte)/i.test(line)) continue;
      // Test fixture'ları: sentetik olduğu açıkça işaretlenmiş değerler gizli
      // anahtar değildir (ayrıca gerçek bir anahtar bu kelimeleri içermez).
      if (/(?:TEST|FAKE|DUMMY|SAMPLE|SECRET|SUPERSECRET|STALE|VALID)/i.test(matchedText)) continue;
      // Değişken/şablon üretimi (ör. `${suggestedAuthToken}`) gizli değer değildir.
      if (/\$\{/.test(matchedText)) continue;
      findings.push({
        file,
        line: index + 1,
        rule: rule.id,
        message: 'Olası gizli anahtar veya kişisel veri.',
      });
    }
  }
}

const report = {
  ok: findings.length === 0,
  scanned: listTrackedFiles().length,
  findings,
};

if (jsonOutput) {
  console.log(JSON.stringify(report, null, 2));
} else if (report.ok) {
  console.log(`Kişisel veri/anahtar taraması temiz (${report.scanned} izlenen dosya).`);
} else {
  console.error(`Kişisel veri/anahtar taraması ${findings.length} bulgu verdi:`);
  for (const finding of findings) {
    const location = finding.line ? `${finding.file}:${finding.line}` : finding.file;
    console.error(`  - [${finding.rule}] ${location} — ${finding.message}`);
  }
}

if (!report.ok) process.exit(1);
