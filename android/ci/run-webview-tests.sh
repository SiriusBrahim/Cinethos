#!/usr/bin/env bash
# Round 16 — gerçek emülatörde WebView instrumentation testleri.
# android-emulator-runner `script` girdisini satır satır çalıştırdığı için bu
# betik tek satır komutla çağrılır: `bash android/ci/run-webview-tests.sh`.
set -euo pipefail

cd "$(dirname "$0")/.."
OUT="$PWD/build/emulator/webview"
mkdir -p "$OUT"
LOG="$OUT/flow.log"
RESULT="$OUT/instrumentation.txt"

fail() {
  echo "::error::$1"
  if [ -f "$LOG" ]; then
    tail -n 20 "$LOG" | while IFS= read -r line; do echo "::error::log: $line"; done
  fi
  exit 1
}
trap 'adb logcat -d > "$OUT/logcat.txt" 2>/dev/null || true' EXIT
: > "$LOG"

APP=app/build/outputs/apk/debug/app-debug.apk
TEST=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
[ -f "$APP" ] || fail "app APK yok: $APP"
[ -f "$TEST" ] || fail "test APK yok: $TEST"
command -v adb >/dev/null 2>&1 || fail "adb bulunamadı; PATH=$PATH"

adb logcat -c >> "$LOG" 2>&1 || true
adb install -r "$APP" >> "$LOG" 2>&1 || fail "app APK kurulamadı"
adb install -r "$TEST" >> "$LOG" 2>&1 || fail "test APK kurulamadı"

adb shell am instrument -w \
  -e class "app.cinethos.mobile.data.migration.LegacyWebViewOriginInstrumentedTest,app.cinethos.mobile.data.migration.LegacyWebViewMigrationEndToEndInstrumentedTest" \
  app.cinethos.mobile.test/androidx.test.runner.AndroidJUnitRunner > "$RESULT" 2>&1 || true
cat "$RESULT" >> "$LOG"
echo "--- instrumentation output (tail) ---"
tail -n 40 "$RESULT"
SUMMARY=$(grep -E "OK \(|FAILURES" "$RESULT" | tail -n 1 || true)
echo "::notice::WebView instrumentation: $SUMMARY"
grep -q "FAILURES" "$RESULT" && fail "WebView instrumentation başarısız (FAILURES)"
# Sınıf filtresi hiçbir testi eşlemezse 'OK (0 tests)' gelir; bunu geçirme.
grep -Eq "OK \([1-9][0-9]* tests\)" "$RESULT" || fail "WebView instrumentation beklenen test sayısını çalıştırmadı: $SUMMARY"
