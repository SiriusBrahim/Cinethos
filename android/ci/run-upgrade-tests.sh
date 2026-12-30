#!/usr/bin/env bash
# Round 16 — kontrollü eski sürüm fixture'ı ile paket yükseltmesi.
# android-emulator-runner `script` girdisini satır satır çalıştırdığı için bu
# betik tek satır komutla çağrılır: `bash android/ci/run-upgrade-tests.sh`.
set -euo pipefail

cd "$(dirname "$0")/.."
OUT="$PWD/build/emulator/upgrade"
mkdir -p "$OUT"
LOG="$OUT/flow.log"

fail() {
  echo "::error::$1"
  if [ -f "$LOG" ]; then
    tail -n 20 "$LOG" | while IFS= read -r line; do echo "::error::log: $line"; done
  fi
  exit 1
}
trap 'adb logcat -d > "$OUT/logcat.txt" 2>/dev/null || true' EXIT
: > "$LOG"

FIXTURE=legacy-fixture/build/outputs/apk/debug/legacy-fixture-debug.apk
APP=app/build/outputs/apk/debug/app-debug.apk
TEST=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
[ -f "$FIXTURE" ] || fail "fixture APK yok: $FIXTURE"
[ -f "$APP" ] || fail "app APK yok: $APP"
[ -f "$TEST" ] || fail "test APK yok: $TEST"
command -v adb >/dev/null 2>&1 || fail "adb bulunamadı; PATH=$PATH"

echo "== fixture install =="
adb install -r "$FIXTURE" >> "$LOG" 2>&1 || fail "fixture APK kurulamadı"

echo "== legacy seed =="
adb logcat -c >> "$LOG" 2>&1 || true
adb shell am start -W -n app.cinethos.mobile/app.cinethos.legacyfixture.LegacySeedActivity >> "$LOG" 2>&1 \
  || fail "legacy seed aktivitesi başlatılamadı"
SEEDED=""
i=1
while [ "$i" -le 60 ]; do
  if adb shell run-as app.cinethos.mobile cat files/legacy-seed.done 2>/dev/null | grep -q ready; then
    SEEDED="yes"
    break
  fi
  sleep 1
  i=$((i + 1))
done
adb shell run-as app.cinethos.mobile cat files/legacy-seed.done >> "$LOG" 2>&1 || true
[ "$SEEDED" = "yes" ] || fail "legacy seed işareti yazılmadı (60 sn)"
adb shell am force-stop app.cinethos.mobile

echo "== native update over fixture (same applicationId and signature) =="
adb install -r "$APP" >> "$LOG" 2>&1 || fail "native APK fixture üzerine kurulamadı"
adb install -r "$TEST" >> "$LOG" 2>&1 || fail "test APK kurulamadı"

echo "== first launch and import verification =="
adb shell am start -W -n app.cinethos.mobile/.MainActivity >> "$LOG" 2>&1 || fail "native uygulama başlatılamadı"
adb shell am instrument -w \
  -e legacyUpgrade true \
  -e class app.cinethos.mobile.data.migration.LegacyUpgradeImportInstrumentedTest \
  app.cinethos.mobile.test/androidx.test.runner.AndroidJUnitRunner > "$OUT/import-result.txt" 2>&1 || true
cat "$OUT/import-result.txt" >> "$LOG"
echo "--- import result (tail) ---"
tail -n 30 "$OUT/import-result.txt"
IMPORT_SUMMARY=$(grep -E "OK \(|FAILURES" "$OUT/import-result.txt" | tail -n 1 || true)
echo "::notice::import verification: $IMPORT_SUMMARY"
grep -q "FAILURES" "$OUT/import-result.txt" && fail "göç doğrulaması başarısız"
grep -Eq "OK \([1-9][0-9]* tests?\)" "$OUT/import-result.txt" || fail "göç doğrulaması test çalıştırmadı: $IMPORT_SUMMARY"

echo "== second launch and persistence verification =="
adb shell am force-stop app.cinethos.mobile
sleep 2
adb shell am start -W -n app.cinethos.mobile/.MainActivity >> "$LOG" 2>&1 || fail "ikinci açılış başarısız"
sleep 3
adb shell am instrument -w \
  -e legacyUpgrade true \
  -e class app.cinethos.mobile.data.migration.LegacyUpgradeRestartInstrumentedTest \
  app.cinethos.mobile.test/androidx.test.runner.AndroidJUnitRunner > "$OUT/restart-result.txt" 2>&1 || true
cat "$OUT/restart-result.txt" >> "$LOG"
echo "--- restart result (tail) ---"
tail -n 30 "$OUT/restart-result.txt"
RESTART_SUMMARY=$(grep -E "OK \(|FAILURES" "$OUT/restart-result.txt" | tail -n 1 || true)
echo "::notice::restart verification: $RESTART_SUMMARY"
grep -q "FAILURES" "$OUT/restart-result.txt" && fail "ikinci açılış doğrulaması başarısız"
grep -Eq "OK \([1-9][0-9]* tests?\)" "$OUT/restart-result.txt" || fail "ikinci açılış doğrulaması test çalıştırmadı: $RESTART_SUMMARY"
