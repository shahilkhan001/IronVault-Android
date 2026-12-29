# IronVault 🔐

**A private, offline-first encrypted credential vault for Android.**

IronVault is designed to securely store and manage passwords, banking credentials, card details, Wi-Fi information and secure notes in one place.

Built with Kotlin and Jetpack Compose, it uses authenticated encryption, Android Keystore and biometric authentication to protect locally stored credentials.

**No account. No cloud synchronization. No internet permission. Your vault stays on your device.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)
![Encryption](https://img.shields.io/badge/Encryption-AES--256--GCM-0F766E)
![Network](https://img.shields.io/badge/Network-Offline-111827)
![Min SDK](https://img.shields.io/badge/Min_SDK-24-4B5563)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

---

## Why IronVault?

Sensitive information such as banking credentials, ATM details, account passwords and recovery codes is often saved in ordinary notes or screenshots.

IronVault provides a dedicated place to manage this information with encrypted local storage, authentication protection and portable encrypted backups.

It is built to be practical for everyday use while keeping your data under your control.

---

## Features

### 🗂️ Organized Credential Management

- **Seven built-in categories:** Internet Banking, Mobile Banking, ATM & Cards, Emails, Apps & Social, Wi-Fi & Devices and Secure Notes.
- **Custom categories:** Create, edit and manage categories with different icons and accent colors.
- **Draggable category grid:** Arrange categories in a two-column layout.
- **Credential organization:** Reorder entries, mark favorites and access recently viewed credentials.
- **Multi-select actions:** Delete, favorite or move multiple credentials between categories.
- **Personalized cards:** Use accent colors and encrypted tags to organize entries.
- **Smart input formatting:** Automatic card number and expiry formatting.

### 🔎 Intelligent Offline Search

IronVault includes a local search engine with:

- Multi-word matching.
- Punctuation-insensitive matching.
- Custom category and tag matching.
- Last-four-digit card/account matching.
- Typo tolerance.

Search operates locally on the unlocked vault.

### 🔑 Password Tools

- Cryptographically secure password generation using `SecureRandom`.
- Password, passphrase and PIN generation.
- Configurable length and character sets.
- Password strength feedback.
- Vault health analysis for identifying weak and reused passwords.

### 🛡️ Authentication and Privacy

- Master password protection.
- Optional biometric unlock using Android `BIOMETRIC_STRONG`.
- Android Keystore integration for biometric key protection.
- Progressive cooldown after repeated failed password attempts.
- Configurable inactivity-based automatic locking.
- Automatic locking when the application moves into the background.
- Screenshot and screen-recording protection using `FLAG_SECURE`.
- Autofill exclusion for sensitive application content.

**Session handling:** Automatic locking clears the active vault key and decrypted credential lists while preserving the current screen and unsaved editor draft in RAM. After unlocking, you can continue where you left off. Manual locking clears the draft and navigation state.

### 📋 Clipboard Protection

- Copied sensitive values are marked with Android's sensitive clipboard flag.
- Automatic clipboard clearing after 30 seconds.
- Live countdown indicator.
- Manual **Clear Now** action.

### 📦 Encrypted Backup and Restore

IronVault supports portable `.ivault` backups.

- Export through Android's Storage Access Framework.
- Independently encrypted backup files.
- Separate backup password, independent of the master password.
- **Merge:** Import credentials while retaining existing entries.
- **Replace All:** Replace existing vault contents with the imported backup.
- Preserves credential ordering, tags and supported customization.
- Backward compatibility with earlier backup formats.

### 🎨 Interface and Experience

- Jetpack Compose and Material 3 interface.
- Midnight Dark and Porcelain Light themes.
- Custom launcher icon and splash screens.
- Compact credential cards and navigation.
- Floating status feedback.
- Optimized empty-state illustrations.

---

## Screenshots

Explore the application interface and its main features:

**[📸 View IronVault Screenshots](docs/screenshots/)**

The screenshots are organized in numbered order to provide a simple walkthrough of the application.

---

## Security Architecture

IronVault uses an envelope-encryption approach to protect credential data.

| Component | Implementation |
|---|---|
| Credential encryption | AES-256-GCM |
| Encryption key | Random 256-bit vault key |
| Key derivation | PBKDF2-HMAC-SHA256 |
| PBKDF2 iterations | 120,000 |
| Salt | Random 32-byte salt |
| GCM initialization vector | Unique random 12-byte IV per record |
| Authentication tag | 128-bit |
| Biometric key protection | Android Keystore |
| Backup encryption | Independent AES-256-GCM encryption |
| Network permissions | INTERNET and ACCESS_NETWORK_STATE excluded |
| Android backup | Disabled |
| Release optimization | R8 and resource shrinking |

### How the protection works

- The master password derives a key used to protect the randomly generated vault key.
- Credential contents are encrypted using the vault key.
- The master password itself is never stored.
- Biometric authentication uses an Android Keystore key to protect a copy of the vault key.
- Exported backups use a separate password and encryption process.
- Sensitive byte and character arrays are explicitly cleared after use where possible.

### Security Considerations

- **No password recovery:** Forgetting the master password prevents access to the existing vault.
- **Backup recovery:** Restoring a backup requires both the `.ivault` file and its backup password.
- **Device changes:** Biometric authentication must be configured again after reinstalling the application.
- **Metadata:** Credential contents, including titles, usernames, passwords, notes and tags, are encrypted. Some organizational metadata, including entry identifiers, category keys, favorites, timestamps, sorting information and category icon/accent settings, remains in plaintext for local indexing and presentation.
- **Clipboard:** Android and device manufacturers control their own clipboard notifications. IronVault marks copied content as sensitive and clears it automatically after 30 seconds.
- **Security audit:** IronVault has not undergone an independent professional security audit.

---

## Technology Stack

| Area | Technology |
|---|---|
| Programming language | Kotlin 2.4.21 |
| UI framework | Jetpack Compose |
| Design system | Material 3 |
| Architecture | MVVM |
| Database | Room 2.7.0 |
| Asynchronous operations | Kotlin Coroutines 1.10.2 |
| Authentication | AndroidX Biometric 1.1.0 |
| Encryption | Java Cryptography Architecture |
| Key management | Android Keystore |
| Image loading | Coil Compose |
| Serialization | `org.json` |
| Build system | Gradle 9.3.1 |
| Android Gradle Plugin | 9.1.1 |
| KSP | 2.3.14 |
| Minimum Android version | Android 7.0 (API 24) |
| Target SDK | 37 |

---

## Project Structure

```text
IronVault/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/ironvault/
│   │   │   │   ├── data/
│   │   │   │   ├── security/
│   │   │   │   ├── ui/
│   │   │   │   └── MainActivity.kt
│   │   │   ├── res/
│   │   │   └── AndroidManifest.xml
│   │   ├── test/
│   │   └── androidTest/
│   └── build.gradle.kts
├── docs/
│   └── screenshots/
├── gradle/
├── build.gradle.kts
├── gradle.properties
├── gradlew
└── settings.gradle.kts
```

---

## Getting Started

### Option 1: Download the APK

1. Visit the [GitHub Releases](https://github.com/shahilkhan001/IronVault-Android/releases) page.
2. Download the latest signed APK.
3. Open the APK on your Android device.
4. Allow installation from the selected source if Android requests permission.
5. Launch IronVault and create your master password.
6. Optionally enable biometric authentication.

### Option 2: Build from Source

**Requirements:**
- Android Studio.
- JDK 21.
- Android SDK compatible with the project configuration.

Clone the repository:

```bash
git clone https://github.com/shahilkhan001/IronVault-Android.git
cd IronVault
```

Open the project in Android Studio and allow Gradle synchronization.

Build the debug APK:

```bash
./gradlew assembleDebug
```

The generated APK will be available at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected device:

```bash
./gradlew installDebug
```

For a production release, generate a signed APK using Android Studio's **Build → Generate Signed App Bundle / APK** option.

---

## Backup and Restore Guide

### Exporting a Backup

1. Open IronVault's Security Settings.
2. Navigate to the backup section.
3. Select the export option.
4. Set a separate backup password.
5. Save the generated `.ivault` file in a safe location.

### Restoring a Backup

1. Install IronVault on the new or existing installation.
2. Set up a new vault with a master password.
3. Open the import option.
4. Select your `.ivault` backup file.
5. Enter the backup password.
6. Choose **Merge** or **Replace All**.

**Important:** Keep the backup file and its password together in a safe recovery plan. Both are required to restore your credentials.

---

## Roadmap

Potential improvements for future versions:

- Expanded automated security and cryptography tests.
- Additional device and tablet layout support.
- More clipboard timeout customization.
- Further accessibility and usability improvements.

---

## License

IronVault is released under the **MIT License**.

You are free to use, modify and distribute the software, including for commercial purposes, provided the original copyright notice and license are retained.

See [LICENSE](LICENSE) for the complete terms.

---

**IronVault — Your credentials. Your device. Your control.**