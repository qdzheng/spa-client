# Android fwknop client

A native Android client for **fwknop** (Firewall Knock Operator) built from scratch using Jetpack Compose, Kotlin, and the native C `libfko` library compiled via Android NDK. 

This client generates Single Packet Authorization (SPA) packets to open firewalls on remote servers running standard `fwknopd`.

## Features
*   **Original libfko Integration**: Compiled directly from fwknop C source code to ensure 100% protocol compliance.
*   **Strong Symmetric Encryption**: Supports Rijndael (AES-256) and HMAC authentication.
*   **Secure Storage**: Keys are encrypted at rest using Android Jetpack Security (`EncryptedSharedPreferences`) backed by Android Keystore (hardware-backed cryptography where available).
*   **QR Code Configuration**: Quick profile setup by scanning fwknop configuration QR codes using CameraX and ML Kit.
*   **Quick Settings Tile**: Trigger knocking for your default profile with a single tap directly from the Android quick settings notification shade.
*   **Network Transport**: Supports sending SPA packets over **UDP**, **TCP**, and **HTTP**.
*   **WAN IP Resolution**: Automatically resolves your client's external WAN IP (via ipify.org) or falls back to local interfaces.

## Screenshots / UI
The UI is built with Jetpack Compose using modern dark aesthetics and neon indicators for knocking states (Resolving IP, Transmitting, and Authorization Status).
<img width="1096" height="2560" alt="Dashboard" src="https://github.com/user-attachments/assets/c22e398a-4b04-43d3-b066-9e90d612c309" />
<img width="1096" height="2560" alt="Edit profile" src="https://github.com/user-attachments/assets/58783a44-dc4b-4866-9c8e-328539401987" />

## Build Instructions

### Prerequisites
1.  **JDK 17** or newer.
2.  **Android SDK** & **Android NDK** (version `28.x` recommended).

### Compile
1.  Clone this repository.
2.  Create a `local.properties` file in the root directory and point to your Android SDK and NDK paths, for example:
    ```properties
    sdk.dir=/path/to/Android/Sdk
    ndk.dir=/path/to/Android/Sdk/ndk/28.2.13676358
    ```
3.  Build the debug APK using the Gradle wrapper:
    ```bash
    ./gradlew assembleDebug
    ```
4.  The compiled APK will be available at:
    `app/build/outputs/apk/debug/app-debug.apk`

## Usage

### 1. Manual Setup / QR Scan
*   Add a server profile manually, or tap the QR Code icon in the top right to scan a profile config.
*   **QR Code Import Format**: Scans space-separated key-value tokens, for example:
    `NAME:My_Server SERVER_IP:192.168.1.10 PORT:62201 KEY_BASE64:u38d9f... HMAC_KEY_BASE64:82jdk3... ACCESS:tcp/22`
    *(Use underscores `_` in place of spaces inside name/command strings)*

### 2. Knocking
*   Tap on the profile card from the dashboard to initiate the knock.
*   Set a profile as **Default** (by tapping the Star icon) to enable one-tap knocking from the **Quick Settings Tile**.

## License
This project is licensed under the GNU General Public License v2.0 (GPL-2.0), inherited from the compiled `libfko` source code libraries.
