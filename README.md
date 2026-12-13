# Jean Paul Zeddy's Game (Android)

**Jean Paul Zeddy's Game** is a 100% offline-first native Android gaming hub built with Kotlin, Jetpack Compose, Material 3, and Room Database — featuring **105 endless playable mini-games** across Puzzle, Arcade, Sports (Basketball Shootout, Penalty Kick Duel, 8-Ball Pool, Same-Screen 2P Air Hockey), Strategy (with 2P Pass-and-Play), Memory & Brain Training, Casual, an **Arcade Shop**, **Family & Friends Leaderboard**, toggleable **Background Music**, and **Dream Pitch Soccer (11v11)** complete with **4 Cups**, **on-pitch Referee & Yellow/Red Cards**, **Live Offline Commentator**, **Cup Penalty Shootouts**, **Formations**, **Stadium Upgrades**, **Custom Club Name**, and **61 purchasable football stars & legends**.

## Download the Universal Android APK from GitHub

Every push to `main` automatically builds and publishes a standalone, non-debuggable, signed universal APK (`JeanPaulZeddysGame.apk`) via **GitHub Actions**:

1. Open your repository's **Releases** page on GitHub (right sidebar → **Releases**) and download **`JeanPaulZeddysGame.apk`**, **OR** go to **Actions** → latest workflow run → **Artifacts** → **`JeanPaulZeddysGame-Android-APK`**.
2. Open the `.apk` file on any Android device (Android 7.0 / API 24 through Android 17 and newer — no upper Android version limit).
3. If Android asks to allow installing apps from your browser, Files app, Xender, or Bluetooth, toggle **Allow from this source** once and tap **Install**.

## Share via Xender & Bluetooth

Because the app is built as a **single universal standalone APK** (no split APKs, no native ABI restrictions, and zero dangerous permissions):
- Anyone who installs the app can share it directly to other Android phones via **Xender** or **Bluetooth**.
- You can also tap **Settings → Share APK via Bluetooth / Xender** right inside the app to send the standalone `JeanPaulZeddysGame.apk` file with one tap.

## Smooth Future Updates (100% Automatic — Zero Coding Needed)

This project is set up so every future APK built on GitHub updates smoothly right over older installs without uninstalling and without wiping saved scores, coins, squads, or trophies:

1. **Automatic Consistent Signing & Auto-Incrementing Version Code**: GitHub Actions automatically uses the same signing certificate across every build and increases the version number each release—so Android shows **Update** directly without asking you to uninstall first.
2. **Lossless Saved Data Migrations & Backups**: All database upgrades preserve existing tables, Android Auto Backup keeps your local database safe, and **Settings → Export / Import Backup** lets anyone save or transfer all progress as a single offline file.
3. **Optional Google Play Keystore**: If you ever choose to publish to the Google Play Store later, you can optionally add `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` in GitHub Secrets to also generate a Play Store `.aab` bundle.
