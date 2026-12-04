# PokéRealm 1.0.0 — Android Installation Guide

This guide explains how to download, verify, and install the **PokéRealm** Android APK (`com.aistudio.pokerealm.vnxkpq`, version `1.0.0`, version code `4`) from **GitHub Releases** or **itch.io** without using the Google Play Store.

---

## Requirements

- **Operating System:** Android 7.0 (Nougat, API 24) or higher (tested up to target SDK Android 16 / API 36)
- **Storage:** At least **150 MB** of free internal storage (covers APK installation, cached Pokédex data, and sprite image cache)
- **Internet Connection:**
  - *Optional* for offline Guest gameplay and locally cached saves
  - *Required* for first-time full Pokédex metadata/sprite enrichment and Google Sign-In / Cloud Firestore backup & sync

---

## Step 1: Download the Official Signed APK

Download `PokeRealm-1.0.0.apk` (and `SHA256SUMS.txt` for verification) **only** from the official release channels:

- **GitHub Releases:** `https://github.com/<owner>/<repo>/releases/tag/v1.0.0` *(placeholder — replace with live URL after publishing)*
- **itch.io:** `https://<creator>.itch.io/pokerealm` *(placeholder — replace with live URL after publishing)*

> **Security Note:** Never install APK files from unverified third-party mirrors or unsigned/debug builds.

---

## Step 2: Verify the File Checksum (Recommended)

Before installing, verify that your downloaded APK matches the official SHA-256 hash published in `SHA256SUMS.txt`.

### On Linux / macOS
```bash
sha256sum -c SHA256SUMS.txt
# macOS alternative:
shasum -a 256 -c SHA256SUMS.txt
```

### On Windows (PowerShell)
```powershell
Get-FileHash .\PokeRealm-1.0.0.apk -Algorithm SHA256
```
Compare the output string against the value listed in `SHA256SUMS.txt`. Both must match exactly (case-insensitive).

---

## Step 3: Install the APK on Your Android Device

### Android 8.0 (Oreo) and Newer
1. Open your **Files** / **Downloads** app (or tap the completed download notification in your browser).
2. Tap **`PokeRealm-1.0.0.apk`**.
3. If Android displays a prompt such as *"For your security, your phone currently isn't allowed to install unknown apps from this source"*:
   - Tap **Settings**.
   - Toggle **Allow from this source** **ON** for the browser or file manager you used.
   - Press **Back** to return to the installer.
4. Tap **Install** and wait for installation to complete.
5. Tap **Open** to launch PokéRealm.
6. *(Recommended)* After installing, return to **Settings → Apps → Special app access → Install unknown apps** and turn the toggle back **OFF**.

### Android 7.0 – 7.1 (Nougat)
1. Open **Settings → Security** (or **Lock screen and security**).
2. Temporarily enable **Unknown sources**.
3. Open your Downloads folder and tap **`PokeRealm-1.0.0.apk`**.
4. Tap **Install**, then **Open** once complete.
5. Return to **Settings → Security** and disable **Unknown sources**.

---

## Google Play Protect Prompt

Because PokéRealm is distributed outside the Google Play Store, Google Play Protect may display a notice asking whether to scan or confirm installation of an app from an unrecognized developer.

- If you verified the SHA-256 checksum from the official release page, tap **More details → Install anyway** (or allow Play Protect to scan the APK first).

---

## Account Modes: Guest vs. Google Sign-In

- **Guest Mode (Offline / Local):** Start playing immediately without signing in. Progress is stored locally on your device in an encrypted-at-rest Room database (subject to device encryption).
  - *Note:* Uninstalling the app removes local Guest saves unless you link a Google account and sync first (`android:allowBackup="false"` is enabled to prevent stale save corruption).
- **Google Sign-In (Cloud Sync):** Sign in using your Google account via Android Credential Manager to back up and synchronize your trainer profile, badges, Pokédex, bag, team, and Adventure World progress across devices.
  - *You can also start as a Guest and link a Google account later from the **Trainer** tab.*

> **For Self-Hosting / Release Maintainers:** Google Sign-In on a signed release APK requires the release keystore's **SHA-1** and **SHA-256** fingerprints to be registered in the Firebase Console (`Project Settings → Your Android App → Add fingerprint`).

---

## Updating from a Previous Version

- **Signed with the same release key:** Simply download and install the newer signed APK on top of your existing installation. Room database migrations (`1 → 7`) preserve existing saves automatically.
- **Switching from a debug build or different signing key:** Android will show *"App not installed as package conflicts with an existing package"*. Sync your save to Google Cloud first (if applicable), uninstall the older build, then install the official `1.0.0` signed APK.

---

## Troubleshooting

| Issue | Cause | Resolution |
| :--- | :--- | :--- |
| **"App not installed" / package conflict** | Previously installed build uses a different signing key (e.g., debug APK) | Back up your save to the cloud (if signed in), uninstall the existing app, and reinstall `PokeRealm-1.0.0.apk`. |
| **"There was a problem parsing the package"** | Corrupted/incomplete download or unsupported Android version (< 7.0 / API 24) | Verify your device runs Android 7.0+, re-download the APK, and verify its SHA-256 checksum. |
| **Google Sign-In fails on release APK** | Release certificate SHA-1/SHA-256 not registered in Firebase Console, or offline network | Check network connectivity; play in Guest Mode offline, or report the issue on GitHub so the maintainer can verify Firebase SHA fingerprints. |
| **Achievement notifications not showing** | Android 13+ notification permission denied | Open **Settings → Apps → PokéRealm → Notifications** and enable notifications. |
| **Sprites/Pokédex descriptions missing** | Device was offline during first catalog sync | Connect to the internet and open the **Pokédex** tab or trigger a manual refresh to cache metadata locally. |

---

## Need Help?

Please report bugs or installation issues via the repository's issue tracker:
`https://github.com/<owner>/<repo>/issues` *(placeholder — replace with live URL after publishing)*

Include your **Android version**, **device model**, **app version (`1.0.0` / code `4`)**, and steps to reproduce.

---

## Credits & Acknowledgements

PokéRealm uses Pokémon data via **Free API Server** ([https://free-api-server.vercel.app/](https://free-api-server.vercel.app/)), backed upstream by **PokéAPI** ([https://pokeapi.co/](https://pokeapi.co/)). Pokémon names, characters, designs, and trademarks belong to **The Pokémon Company, Nintendo, Game Freak, and Creatures Inc.** PokéRealm is an independent, unofficial fan-made project. See `CREDITS.md` or **Settings → Credits & Acknowledgements** in-game for full details.
