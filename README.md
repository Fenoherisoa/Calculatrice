# RFC CALCULATOR VAULT

**Brand:** `RFC OFFICE`  
**Application Name:** `RFC CALCULATOR VAULT`  
**Package ID:** `com.rfcoffice.calculatorvault`  
**Minimum Android:** `8.0 Oreo` (API 26) · **Target / Compile SDK:** `35` (Android 15)  
**Verified Target Device Class:** Redmi Note 11 Pro+ 5G (1080×2400, 20:9, MIUI / HyperOS) & standard Android smartphones

---

## 1. Architecture & Privacy Guarantees

**RFC CALCULATOR VAULT** is a 100% offline Android application written in **Kotlin**, **Jetpack Compose**, and **Material 3**.

- **Zero Internet Permission**: `AndroidManifest.xml` does **not** declare `INTERNET` or `ACCESS_NETWORK_STATE`. No data can ever be sent to external servers.
- **Disguised Calculator Interface**: Launches as `Calculator` with black, charcoal, metallic gray, white, and turquoise styling (`+`, `−`, `×`, `÷`, `%`, `.`, `AC`, `±`, `⌫`, `=`).
- **No Hardcoded PIN**: First launch requires creating a 4–12 digit secret PIN and a recovery question/answer. PINs are hashed with salted `PBKDF2WithHmacSHA256` (120,000 iterations) and wrapped via `AndroidKeyStore` AES-256-GCM.
- **Encrypted Storage & AES-GCM**:
  - `VaultDatabase` uses **Room + SQLCipher** (`4.6.1`) with a random 256-bit passphrase wrapped in `AndroidKeyStore`.
  - **Saved Records** bodies are additionally encrypted with `AndroidKeyStore` AES-256-GCM.
  - Exported `.rfcvault` backup files are encrypted with **AES-256-GCM** using a key derived from the user's backup passphrase (`PBKDF2WithHmacSHA256`).
- **Inactivity & Background Auto-Lock**: Automatically locks on backgrounding (`ProcessLifecycleOwner`) and after configurable touch inactivity (`15s`, `1 min`, `5 min`). `FLAG_SECURE` prevents screenshots and recents previews while unlocked.
- **Android OS Restrictions Respected**:
  - `READ_SMS` and `READ_CALL_LOG` are requested only inside the unlocked vault after an explicit permission explanation dialog.
  - Writing SMS back to the system SMS store requires temporarily holding `RoleManager.ROLE_SMS` (Android 10+) or Default SMS App status (Android 8–9). If not granted by the OS, the app cleanly explains the restriction and offers the system role prompt rather than bypassing security.

---

## 2. Project Structure

```
android-project/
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
        │       ├── sms/SmsRoleComponents.kt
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
1. Push the contents of `android-project/` to a GitHub repository.
2. Open the **Actions** tab and run **Build RFC Calculator Vault Debug APK** (`.github/workflows/build-apk.yml`).
3. Download the generated `rfc-calculator-vault-debug-apk` artifact (`app-debug.apk`) and install it on your Redmi Note 11 Pro+ 5G or Android 8.0+ phone.

### Option B: Android Studio (Recommended Locally)
1. Open **Android Studio Ladybug (2024.2.1+)** with **JDK 17** and **Android SDK Platform 35**.
2. Choose **File → Open** and select the extracted `android-project/` folder.
3. Wait for Gradle Sync, then select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Find the APK at `app/build/outputs/apk/debug/app-debug.apk`.

### Option C: Command Line (Gradle)
```bash
gradle testDebugUnitTest
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
