# Cinethos Android test APK — signing and installation

This document describes the stable signing setup for native Android test builds.

## Why a previous installation may reject an APK

Android accepts an in-place update only when the package ID and signing certificate match. The previous CI workflow used the runner's default debug keystore. GitHub-hosted runners are disposable, so a later run may use a different debug certificate. Android then requires uninstalling the old package before installing the new one.

## One-time persistent test key

Create a dedicated test key on a trusted computer. Do not commit the keystore to Git.

PowerShell (Windows):

```powershell
keytool -genkeypair -v -keystore cinethos-test.jks -storetype JKS -keyalg RSA -keysize 2048 -validity 10000 -alias cinethos-test
$base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD\cinethos-test.jks"))
$base64 | Set-Clipboard
```

Keep the keystore password and key password safe. They may be the same, but remember the values entered into `keytool`.

In GitHub, open **SiriusBrahim/Cinethos → Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret name | Value |
|---|---|
| `CINETHOS_DEBUG_KEYSTORE_BASE64` | Base64 text copied to clipboard |
| `CINETHOS_DEBUG_STORE_PASSWORD` | Keystore password |
| `CINETHOS_DEBUG_KEY_ALIAS` | `cinethos-test` |
| `CINETHOS_DEBUG_KEY_PASSWORD` | Password for the key alias |

The workflow decodes the keystore into the temporary runner directory, uses it to sign the debug APK, and does not write the key into the repository. All four secrets must be configured together. If they are absent, the workflow warns and falls back to the ephemeral runner debug key; such an APK is not guaranteed to update a previous CI installation.

## Installing the first persistently signed APK

The persistent key will differ from the ephemeral keys used by earlier CI builds. Therefore, the first installation after setting up these secrets may require a one-time uninstall of the old test app. Export/backup the app's local data before uninstalling if it matters to you.

After installing the first persistently signed APK, future CI builds use the same certificate and can be installed over the existing app. The workflow run number is used as the Android `versionCode`, so later test builds have a higher version.

## Downloading the APK

For a successful push build on `ANDROID_NATIVE`, open the GitHub repository's **Releases** page and download the `.apk` asset from the latest **Cinethos Android Test** prerelease. The Actions artifact named `Cinethos-Android-APK` is also retained for 14 days and contains only the APK.

The release asset is published only after the Android build, Robolectric tests, and live TMDB integration checks complete successfully. PR runs validate the build but do not publish releases.

## Release signing and versionCode

Release builds read signing material only from environment variables. All four must be set together; a missing value fails the build instead of producing a wrongly signed APK.

| Variable | Value |
|---|---|
| `CINETHOS_RELEASE_KEYSTORE_FILE` | Absolute path to the release keystore file on the build machine |
| `CINETHOS_RELEASE_STORE_PASSWORD` | Keystore password |
| `CINETHOS_RELEASE_KEY_ALIAS` | Key alias |
| `CINETHOS_RELEASE_KEY_PASSWORD` | Key password |

No keystore or password is stored in this repository. Without these variables `assembleRelease` produces an unsigned APK that cannot be installed; it is only useful for compile checks.

The Android `versionCode` uses `CINETHOS_VERSION_CODE` when set, otherwise the GitHub Actions run number, otherwise `1`. Every release that updates an installed app must have the same `applicationId` (`app.cinethos.mobile`), the same signing certificate and a strictly higher `versionCode`.

## Security

- Never commit the `.jks` file, its passwords, or its Base64 representation.
- Do not share the signing key with third parties.
- This is a dedicated test-signing key, not the eventual Play Store production signing key.
