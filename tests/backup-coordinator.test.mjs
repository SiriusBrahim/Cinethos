import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const REPO_ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const { backupPersistenceFailure } = await import('../src/hooks/useProfileBackupCoordinator.ts');

test('Yedek içe aktarma: başarısız kalıcılık sonucu başarı sayılmaz', () => {
  assert.equal(backupPersistenceFailure(undefined), null);
  assert.equal(backupPersistenceFailure({ ok: true, failures: [] }), null);
  assert.match(
    backupPersistenceFailure({ ok: false, failures: ['room:write failed', 'room:read failed'] }),
    /room:write failed, room:read failed/,
  );
  assert.match(backupPersistenceFailure({ ok: false }), /doğrulanamadı/);
});

test('Yedek içe aktarma: persistProfilesBestEffort sonucu kontrol edilir ve Room doğrulaması legacy kaynak kullanmaz', () => {
  const source = fs.readFileSync(
    path.join(REPO_ROOT, 'src/hooks/useProfileBackupCoordinator.ts'),
    'utf8',
  );
  assert.match(source, /const persistResult = await persistProfiles\?\.\(nextProfilesWithKunye\)/);
  assert.match(source, /backupPersistenceFailure\(persistResult\)/);
  assert.match(source, /if \(persistFailure\) throw new Error\(persistFailure\)/);
  assert.match(
    source,
    /loadRoomProfileHydration\(\s*stage3Persistence\.read,\s*\(id\) => readRoomProfileView\(stage3Persistence\.read, id\),\s*null,?\s*\)/,
  );
  // Başarı bildirimi yalnızca try bloğu tamamlandıktan sonra yapılır.
  assert.ok(source.indexOf("confirmNextBulkSyncRef.current = true") > source.indexOf('verifyRoomBackup(nextProfilesWithKunye'));
  const confirmIndex = source.indexOf('confirmNextBulkSyncRef.current = true');
  assert.ok(confirmIndex >= 0);
  assert.ok(source.indexOf('Yedek başarıyla içe aktarıldı', confirmIndex) > confirmIndex);
});
