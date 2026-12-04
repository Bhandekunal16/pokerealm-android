# PokéRealm 1.0.0 — Permanent Release Signing & Firebase Setup Guide

**Application:** PokéRealm (`com.aistudio.pokerealm.vnxkpq`)  
**Version:** `1.0.0` (`versionCode = 4`)  
**Current Signing Status:** **NOT CONFIGURED** (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` are all `UNSET`; no release keystore exists in this environment).

> **Security Rules:**
> - Never generate a throwaway/dummy keystore for public release.
> - Never store a release keystore inside the Git repository.
> - Never commit, hardcode, or print keystore passwords in logs or CI output.
> - Never distribute an unsigned APK, unsigned intermediate AAB, or `app-debug.apk`.

---

## 1. Current Gradle Signing Configuration (`app/build.gradle.kts`)

The existing `signingConfigs.release` block (preserved verbatim without modification) reads:

| Property | Source in `app/build.gradle.kts` |
| :--- | :--- |
| `storeFile` | `System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"` |
| `storePassword` | `System.getenv("STORE_PASSWORD")` |
| `keyAlias` | `"upload"` *(fixed literal — see note below)* |
| `keyPassword` | `System.getenv("KEY_PASSWORD")` |

> **Configuration Note:** `app/build.gradle.kts` fixes `keyAlias = "upload"` rather than reading a `KEY_ALIAS` environment variable (and is kept untouched per platform signing configuration preservation rules). Generate your permanent keystore with `-alias upload` so it works with zero build-file modifications. If an existing production keystore uses a different alias, update `keyAlias` only in your local private build environment after confirming compatibility.

`.gitignore` already excludes: `*.jks`, `*.keystore`, `*.p12`, `*.pepk`, `signing.properties`, `keystore.properties`, `.env`, and `debug.keystore`.

---

## 2. Generate a Permanent Upload Keystore (Run Locally, Outside Git)

Run these commands on your own trusted machine (not in a temporary cloud container):

```bash
mkdir -p "$HOME/.pokerealm"
chmod 700 "$HOME/.pokerealm"

keytool -genkeypair -v \
  -keystore "$HOME/.pokerealm/pokerealm-upload.jks" \
  -storetype PKCS12 \
  -alias upload \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

Enter strong, unique passwords interactively when prompted (do not pass passwords as command-line arguments where they are saved in shell history).

---

## 3. Backup & Recovery Guidance (CRITICAL)

- Store `pokerealm-upload.jks` in **at least two independent encrypted backups** outside the Git repository (e.g., encrypted offline USB drive + encrypted personal vault).
- Store `STORE_PASSWORD`, `KEY_ALIAS` (`upload`), and `KEY_PASSWORD` in a dedicated password manager.
- **Why this matters for GitHub Releases & itch.io:** Direct APK distribution does **not** have Google Play App Signing key reset/recovery. **If you lose your permanent signing key or its passwords, Android will reject in-place updates signed with a different key.** Existing players would have to uninstall PokéRealm (permanently deleting unsynced local Guest saves because `android:allowBackup="false"`) before installing a future version.

---

## 4. Firebase Release Certificate Fingerprints

### Why Required
`FirebaseAuthDataSource.kt` implements Google Sign-In using Jetpack **Credential Manager** (`GetGoogleIdOption` / `GetSignInWithGoogleOption` + `R.string.default_web_client_id`) exchanging `GoogleIdTokenCredential` tokens with **Firebase Authentication** (`GoogleAuthProvider.getCredential`). **Guest Mode** works offline without certificates, but live **Google Sign-In** on a signed release APK requires registering the release certificate's SHA fingerprints in Firebase Console.

- **Verified `app/google-services.json`:** Present; `project_id = gen-lang-client-0086316612`.
  - **PokéRealm Android App:** `com.aistudio.pokerealm.vnxkpq` (`mobilesdk_app_id = 1:647072704676:android:6d22cc3b6b6747a261de31`), currently has **1** Android OAuth SHA-1 fingerprint registered (`f785c870030d25d2ada7e79a1f03a955296d3114`).
  - **Sibling App (do not modify):** `com.aistudio.parallax4d.kxqvzm` (`1:647072704676:android:5051e9873d74b09661de31`).
- **Updated `google-services.json`:** After registering your release SHA-1 and SHA-256 in Firebase Console, re-downloading `app/google-services.json` is recommended so the bundled `oauth_client` list stays in sync (and required if Firebase updates any OAuth client ID).

### Extract Fingerprints
```bash
keytool -list -v \
  -keystore "$HOME/.pokerealm/pokerealm-upload.jks" \
  -alias upload
```
Copy both the **SHA-1** and **SHA-256** lines under `Certificate fingerprints`.

### Register in Firebase Console (Manual Step)
1. Open [Firebase Console](https://console.firebase.google.com/) → select project **`gen-lang-client-0086316612`**.
2. Go to **Project Settings** → **Your apps** → select Android app **`com.aistudio.pokerealm.vnxkpq`**.
3. Click **Add fingerprint**, paste the release **SHA-1**, and save.
4. Click **Add fingerprint**, paste the release **SHA-256**, and save.
5. If Firebase updates the OAuth client configuration, download the refreshed `google-services.json` to `app/google-services.json` before building.
6. Verify live Google Sign-In on a physical device running the signed release APK (configuration check alone does not confirm live OAuth round-trip).

---

## 5. Build, Verify & Stage the Signed Release APK

From the repository root on your local machine:

```bash
export KEYSTORE_PATH="$HOME/.pokerealm/pokerealm-upload.jks"
export KEY_ALIAS="upload"
read -rs -p "Keystore password: " STORE_PASSWORD; echo
read -rs -p "Key password: " KEY_PASSWORD; echo
export STORE_PASSWORD KEY_PASSWORD

# Validate keystore file and confirm alias "upload" exists before packaging
keytool -list -keystore "$KEYSTORE_PATH" -alias "${KEY_ALIAS:-upload}" -storepass:env STORE_PASSWORD >/dev/null \
  && echo "Keystore and alias verified."

# Build signed release APK
# (Use `gradle` in AI Studio environments; `./gradlew` works in standard local Android Studio clones)
gradle :app:assembleRelease --console=plain
```

### Verify Signature & Manifest
```bash
apksigner verify --verbose --print-certs \
  app/build/outputs/apk/release/app-release.apk

apkanalyzer manifest print \
  app/build/outputs/apk/release/app-release.apk | head -n 20
```
Confirm all of the following:
- Signature verification reports **`Verifies`** (v1/v2/v3 schemes valid)
- `package="com.aistudio.pokerealm.vnxkpq"`
- `android:versionName="1.0.0"`
- `android:versionCode="4"`
- `android:allowBackup="false"`
- `android:debuggable` is **absent** (`false`)

### Stage APK & Generate SHA-256 Checksum
```bash
cp app/build/outputs/apk/release/app-release.apk "release/PokéRealm-1.0.0.apk"
(cd release && sha256sum "PokéRealm-1.0.0.apk" > SHA256SUMS.txt && sha256sum -c SHA256SUMS.txt)
ls -lh "release/PokéRealm-1.0.0.apk" release/SHA256SUMS.txt
cat release/SHA256SUMS.txt
```

### Clear Passwords from Shell Session
```bash
unset STORE_PASSWORD KEY_PASSWORD KEYSTORE_PATH KEY_ALIAS
```
