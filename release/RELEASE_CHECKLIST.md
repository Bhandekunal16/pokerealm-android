# PokéRealm 1.0.0 — Final Release Checklist

**Package:** `com.aistudio.pokerealm.vnxkpq` · **Version:** `1.0.0` (`versionCode = 4`)  
**Targets:** GitHub Releases (`v1.0.0`) & itch.io (Free Android APK)

---

## 1. Source, Configuration & Security Audit
- [x] `applicationId = "com.aistudio.pokerealm.vnxkpq"`, `versionName = "1.0.0"`, `versionCode = 4` verified
- [x] Merged release manifest: `android:debuggable` absent (`false`)
- [x] `android:allowBackup="false"` with explicit `backup_rules.xml` & `data_extraction_rules.xml` exclusions verified
- [x] HTTPS-only API enforcement verified (`PokemonApiService.normalizeBaseUrl`)
- [x] Zero hardcoded private keys, passwords, or API secrets in `app/src/main/java/`
- [x] Release error logs redact personal account data (`FirestoreErrorHelper.kt`)
- [x] Owner-only, deny-by-default Cloud Firestore rules verified (`firestore.rules`)
- [x] Room `v7` non-destructive migrations (`MIGRATION_1_2` … `MIGRATION_6_7`) preserved
- [x] In-game **Credits & Acknowledgements** screen wired with clickable HTTPS `Intent.ACTION_VIEW` links (`https://free-api-server.vercel.app/` & `https://pokeapi.co/`)
- [x] ProGuard/R8 keep rules present (`app/proguard-rules.pro`); `isMinifyEnabled = false` documented
- [x] `.gitignore` excludes `*.jks`, `*.keystore`, `*.p12`, `*.pepk`, `signing.properties`, `keystore.properties`, `.env`, `debug.keystore`

## 2. Automated Testing & Pre-Signing Build
- [x] Android unit, Robolectric & Compose UI suites verified (**156 total** across 19 suites: **119 / 119** full baseline + **37** new targeted tests covering 2.5D overworld camera, floating HUD controls, Pokémon Transfer & enhanced 1v1 battle system)
- [x] Firestore rules emulator suite passed (**5 / 5**, `firebase emulators:exec --only firestore "node --test firestore.test.js"`)
- [x] Debug APK built (`app/build/outputs/apk/debug/app-debug.apk`, `33M`)
- [x] Release pre-signing tasks (`compileReleaseKotlin`, DEX, resource optimization, ART profile, `lintVitalRelease`) passed

## 3. Permanent Release Signing (BLOCKER — Manual)
- [ ] Generate permanent `upload` keystore outside Git (`$HOME/.pokerealm/pokerealm-upload.jks`) — see `SIGNING_SETUP_GUIDE.md`
- [ ] Store encrypted backups of keystore & passwords in ≥ 2 independent locations
- [ ] Extract release **SHA-1** & **SHA-256** fingerprints via `keytool -list -v`
- [ ] Register release **SHA-1** & **SHA-256** in Firebase Console (`gen-lang-client-0086316612` → `com.aistudio.pokerealm.vnxkpq`)
- [ ] Build signed release APK (`gradle :app:assembleRelease --console=plain`)
- [ ] Verify APK signature with `apksigner verify --verbose --print-certs`
- [ ] Verify manifest fields with `apkanalyzer manifest print`
- [ ] Copy verified APK to `release/PokéRealm-1.0.0.apk`
- [ ] Generate `release/SHA256SUMS.txt` using `sha256sum`

## 4. Release Staging Folder (`release/`)
- [x] `release/RELEASE_NOTES_1.0.0.md`
- [x] `release/INSTALLATION_GUIDE.md`
- [x] `release/CREDITS.md`
- [x] `release/RELEASE_CHECKLIST.md`
- [ ] **`release/PRIVACY_POLICY.md`** *(MISSING — BLOCKER: author a real privacy policy reflecting your Firebase/Google Sign-In & data-retention commitments; do not publish with an invented placeholder)*
- [ ] **`release/PokéRealm-1.0.0.apk`** *(PENDING signing — never place unsigned or debug APK here)*
- [ ] **`release/SHA256SUMS.txt`** *(PENDING signed APK)*

## 5. Physical-Device Regression Testing (BLOCKER — Manual)
- [ ] Execute all 30 scenarios in `PHYSICAL_DEVICE_TEST_REPORT.md` on real Android hardware using the signed `1.0.0` APK (0/30 run so far)
- [ ] Confirm live Google Sign-In works with registered release SHA fingerprints
- [ ] Confirm in-game **Settings → Credits & Acknowledgements** links open in device browser

## 6. Intellectual Property & Licensing Review (BLOCKER — Manual Legal Review)
- [x] Accurate attributions in place for **Free API Server** (`https://free-api-server.vercel.app/`), **PokéAPI** (`https://pokeapi.co/`), and Pokémon rights holders
- [x] Asset attribution & IP inventory documented in `CREDITS.md`
- [ ] Resolve third-party Pokémon copyright/trademark usage & remote `PokeAPI/sprites` URLs before public distribution (obtain authorization or replace with original IP/assets)
- [ ] Confirm preferred license in `LICENSE`

## 7. Distribution Preparation (Do NOT Publish Without Explicit Approval)
- [ ] Capture 4–6 screenshots from the signed `1.0.0` build on a physical device
- [ ] Prepare `630 × 500 px` cover image for itch.io (`ITCH_IO_DISTRIBUTION.md`)
- [ ] Replace `<owner>/<repo>` and `<creator>` placeholder URLs in `README.md`, `INSTALLATION_GUIDE.md`, and `ITCH_IO_DISTRIBUTION.md`
- [ ] **GitHub Releases:** Create tag `v1.0.0`, title `PokéRealm 1.0.0`, attach signed APK, `SHA256SUMS.txt`, release notes, install guide, credits & privacy policy
- [ ] **itch.io:** Create free Android project page using `ITCH_IO_DISTRIBUTION.md`, upload signed APK & `SHA256SUMS.txt`
- [ ] Obtain explicit developer/owner sign-off before making release public
