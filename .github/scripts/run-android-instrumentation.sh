#!/usr/bin/env bash
# Runs connected Compose instrumentation tests on the CI emulator, keeps the
# Gradle log and pulls generated theme screenshots for artifact upload.
set -u

mkdir -p android/app/build/outputs/screenshots
cd android || exit 1

gradle connectedDebugAndroidTest --no-daemon --build-cache > app/build/outputs/connected-test.log 2>&1
status=$?
cat app/build/outputs/connected-test.log

adb pull /sdcard/Android/data/app.cinethos.mobile/files/screenshots app/build/outputs/screenshots || true

if [ "$status" -ne 0 ]; then
  {
    echo '### Connected test failure excerpt'
    echo '```'
    tail -n 80 app/build/outputs/connected-test.log
    echo '```'
  } >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
fi

exit "$status"
