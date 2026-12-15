# RFC CALCULATOR VAULT

**Brand:** `RFC OFFICE`  
**Application Name:** `RFC CALCULATOR VAULT`  
**Package ID:** `com.rfcoffice.calculatorvault`  
**Minimum Android:** `8.0 Oreo` (API 26) · **Target / Compile SDK:** `35` (Android 15)  
**Design target:** Redmi Note 11 Pro+ 5G (1080×2400, 20:9, MIUI / HyperOS) and standard Android smartphones. Device testing has not yet been performed.

---

## 1. Architecture & Privacy Guarantees

**RFC CALCULATOR VAULT** is an Android application written in **Kotlin**, **Jetpack Compose**, and **Material 3**. It has no `INTERNET` permission or remote monitoring code. Exported backups leave the device only when the user explicitly shares the encrypted file.

- **Local-first privacy**: `AndroidManifest.xml` does not declare `INTERNET` or `ACCESS_NETWORK_STATE`. SMS, call-log, and contacts permissions are requested only for their related features after the user enters the vault.
- **Disguised Calculator Interface**: Launches as `Calculator` with black, charcoal, metallic gray, white, and turquoise styling (`+`, `−`, `×`, `÷`, `%`, `.`, `AC`, `±`, `⌫`, `=`).
- **No Hardcoded PIN**: First launch requires creating a 4–12 digit secret PIN and a recovery question/answer. PINs are hashed with salted `PBKDF2WithHmacSHA256` (120,000 iterations) and wrapped via `AndroidKeyStore` AES-256-GCM.
- **Encrypted Storage & AES-GCM**:
  - `VaultDatabase` uses **Room + SQLCipher** (`4.6.1`) with a random 256-bit passphrase wrapped in `AndroidKeyStore`.
  - **Saved Records** bodies are additionally encrypted with `AndroidKeyStore` AES-256-GCM.
  - Exported `.rfcvault` backup files are encrypted with **AES-256-GCM** using a key derived from the user's backup passphrase (`PBKDF2WithHmacSHA256`); new exports require at least 8 characters.
- **Inactivity & Background Auto-Lock**: Automatically locks on backgrounding (`ProcessLifecycleOwner`) and after configurable touch inactivity (`15s`, `1 min`, `5 min`). `FLAG_SECURE` prevents screenshots and recents previews while unlocked.
- **SMS role safety**: The app does not request the default SMS role or write to the system SMS provider because it is not a full messaging client. SMS records can be imported from encrypted backups into the vault.
- **Safe database upgrades**: Room uses an explicit version 1-to-2 migration and does not fall back to destructive database recreation. Unsupported migrations fail rather than deleting existing records.
- **Adaptive launcher icon**: Includes layered adaptive icon assets and a monochrome Android 13+ variant.
  - `READ_SMS` and `READ_CALL_LOG` are requested only inside the unlocked vault after an explicit permission explanation dialog.

---

## 2. Project Structure

```
.
├── .github/workflows/build-apk.yml
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/libs.versions.toml
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/
        │   └── kotlin/com/rfcoffice/calculatorvault/
        │       ├── MainActivity.kt
        │       ├── RfcVaultApplication.kt
        │       ├── di/AppContainer.kt
        │       ├── domain/CalculatorEngine.kt
        │       ├── security/ (KeystoreManager, PinSecurityManager, BiometricAuthManager, EncryptedBackupCrypto)
        │       ├── data/local/ (VaultDatabase, Entities, DAOs)
        │       ├── data/collector/ (SmsCollector, CallLogCollector, PermissionAndRoleHelper)
        │       ├── data/backup/ (BackupSerializer, VaultRepository)
        │       ├── worker/ (AutoBackupWorker, BackupScheduler)
        │       └── ui/
        │           ├── theme/Theme.kt
        │           ├── calculator/ (CalculatorViewModel, CalculatorScreen)
        │           └── vault/ (VaultViewModel, VaultShellScreen, SmsArchiveScreen, CallLogArchiveScreen, SavedRecordsScreen, BackupCenterScreen, SecuritySettingsScreen)
        └── test/kotlin/com/rfcoffice/calculatorvault/
            ├── CalculatorEngineTest.kt
            └── BackupSerializerTest.kt
```

---

## 3. Building the Debug APK

### Option A: Automated Build via GitHub Actions
1. Push the repository to GitHub or open the **Actions** tab and run **Build RFC Calculator Vault Debug APK**.
2. The workflow runs unit tests and builds the debug APK on pushes, pull requests, or manual dispatch.
3. Download `rfc-calculator-vault-debug-apk` from the completed workflow run's **Artifacts** section.

### Option B: Android Studio
1. Install **JDK 17** and **Android SDK Platform 35**.
2. Open this repository in Android Studio and allow Gradle sync to finish.
3. Run the `testDebugUnitTest` and `assembleDebug` Gradle tasks.

### Option C: Command line
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions has successfully run the unit tests, assembled the debug APK, and uploaded it as an artifact. No on-device validation has been performed yet.
