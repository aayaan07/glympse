<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Glympse App Icon" width="108" />

<h1>Glympse</h1>

<p>
  <strong>100% offline, privacy-first Android expense tracker for Indian bank and UPI SMS.</strong>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-7.0%2B-1F2937?logo=android&logoColor=3DDC84" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
  <img src="https://img.shields.io/badge/Network-100%25%20Offline-10B981" alt="100% Offline" />
  <a href="https://www.gnu.org/licenses/gpl-3.0.en.html">
    <img src="https://img.shields.io/badge/License-GPL--3.0-2563EB" alt="License: GNU GPL v3.0" />
  </a>
  <a href="https://x.com/aayaan_07">
    <img src="https://img.shields.io/badge/Follow-%40aayaan__07-111111?logo=x&logoColor=white" alt="Follow @aayaan_07" />
  </a>
</p>

<p>
  <a href="https://github.com/aayaan07/glympse/releases">
    <img src="https://img.shields.io/badge/Download_APK-Latest_Release-0F388A?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
  </a>
</p>

<img src="assets/glympse-preview.png" alt="Glympse Android App Preview" width="100%" />

</div>

---

## Features

- **100% Offline & Private**: Declares no `INTERNET` or `ACCESS_NETWORK_STATE` permissions (`allowBackup="false"`). Your SMS and financial data never leave your device.
- **3-Stage SMS Parsing Engine**: Only accepts verified TRAI DLT (`-S` / `-T`) headers, blocks OTPs, promotional spam, failed transactions, and unpaid bill reminders, and extracts amounts, merchants, VPAs, account digits, and 12-digit UTRs.
- **Smart Reconciliation**: Deduplicates dual UPI/bank alerts by UTR and links matching debit/credit legs across your own accounts as **Self-Transfers**.
- **Interactive Analytics & Budgeting**: Monthly and per-category spending limits with Safe Daily Spend pacing, proportional category bubbles, top merchants, and a **12-Week Spend Intensity** heatmap.
- **Themes & Backups**: Auto / Light / Dark modes with 5 color palettes (`Royal Sapphire`, `Emerald Jade`, `Crimson Ruby`, `Royal Amethyst`, `Obsidian Gold`) and portable JSON/CSV backups via Android's Storage Access Framework.

---

## Build From Source

### Requirements
- **Android Studio** (or **Gradle 9.x** + **JDK 11+**)
- **Android SDK**: Compile / Target SDK **API 36**, Min SDK **API 24** (Android 7.0+)

### Steps
```bash
git clone https://github.com/aayaan07/glympse.git
cd glympse
```

* **Android Studio**: Open the folder, wait for Gradle sync, and click **Run** or **Build → Build APK(s)**.
* **Command Line**: Ensure `ANDROID_HOME` (or `local.properties` `sdk.dir`) is set, then run:
  ```bash
  gradle assembleDebug
  gradle :app:testDebugUnitTest
  ```
* **Signed Release APK**: Use **Build → Generate Signed App Bundle or APK...** in Android Studio, or pass `KEYSTORE_PATH`, `KEY_ALIAS`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables before running `gradle assembleRelease`.

---

## Contributing

Contributions of any kind that improve Glympse—bug fixes, new bank/UPI SMS parser patterns, UI polish, or tests—are welcome! Please ensure all changes keep the app **safe and strictly offline-first** (no `INTERNET` permissions, telemetry, analytics, or external data sharing).

1. Fork the repository and create a feature branch.
2. Run `gradle :app:testDebugUnitTest` to verify existing checks pass.
3. Open a pull request describing your changes.

---

## License

This project is licensed under the **[GNU General Public License v3.0 (GPL-3.0)](https://www.gnu.org/licenses/gpl-3.0.en.html)**. You are free to use, study, modify, and share this software, provided that any distributed modifications are also made available under the same license.
