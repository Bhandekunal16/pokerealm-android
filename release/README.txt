PokéRealm 1.0.0 — Release Staging Folder
========================================

Currently staged:
  - RELEASE_NOTES_1.0.0.md
  - INSTALLATION_GUIDE.md
  - CREDITS.md

Pending local release signing (add AFTER signing on your secure machine):
  - PokéRealm-1.0.0.apk
  - SHA256SUMS.txt

IMPORTANT:
  - Do NOT place unsigned APKs, debug APKs, or intermediate .aab files here.
  - Do NOT place keystore files (*.jks, *.keystore), passwords, or .env files here.

Quick staging commands (run from repository root after exporting KEYSTORE_PATH,
STORE_PASSWORD, KEY_ALIAS="upload", and KEY_PASSWORD):

  gradle :app:assembleRelease --console=plain
  apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
  cp app/build/outputs/apk/release/app-release.apk "release/PokéRealm-1.0.0.apk"
  (cd release && sha256sum "PokéRealm-1.0.0.apk" > SHA256SUMS.txt)

See ../FREE_DISTRIBUTION_RELEASE_REPORT.md for complete keystore generation,
backup, Firebase SHA fingerprint registration, physical-device testing,
IP/licensing review, and publishing instructions.
