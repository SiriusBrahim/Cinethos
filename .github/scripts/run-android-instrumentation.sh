#!/usr/bin/env bash
# Runs connected Compose instrumentation tests on the CI emulator, keeps the
# Gradle log and pulls generated theme screenshots for artifact upload.
set -u

mkdir -p android/app/build/outputs/screenshots
cd android || exit 1

gradle connectedDebugAndroidTest --no-daemon --build-cache > app/build/outputs/connected-test.log 2>&1
status=$?
cat app/build/outputs/connected-test.log

{
  echo "adb root:"
  adb root || true
  adb wait-for-device || true
  echo "adb pull internal screenshots:"
  adb pull /data/user/0/app.cinethos.mobile/files/screenshots app/build/outputs/screenshots || true
  if ! ls app/build/outputs/screenshots/*.png >/dev/null 2>&1; then
    echo "run-as tar fallback:"
    if adb exec-out run-as app.cinethos.mobile sh -c 'cd files/screenshots && tar -cf - .' > /tmp/cinethos-screenshots.tar 2>> app/build/outputs/screenshot-pull.log; then
      tar -xf /tmp/cinethos-screenshots.tar -C app/build/outputs/screenshots || true
    fi
  fi
  echo "pulled files:"
  find app/build/outputs/screenshots -type f | sort || true
} >> app/build/outputs/screenshot-pull.log 2>&1

if [ "$status" -ne 0 ]; then
  {
    echo '### Connected test failure excerpt'
    echo '```'
    tail -n 80 app/build/outputs/connected-test.log
    echo '```'
  } >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
fi

exit "$status"
