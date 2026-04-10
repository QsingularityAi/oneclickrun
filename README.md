# OneClickRun - Automotive SSH Command Executor

A production-grade Android application designed for automotive/embedded environments that provides a streamlined interface for executing SSH commands on QNX/Linux head units.

## 📋 Overview

OneClickRun simplifies remote diagnostics and deployment on automotive IVI (In-Vehicle Infotainment) systems by providing:

- **Single-button operation** - Prominent Material Design button for one-tap command execution
- **Dual authentication** - Support for both password and private key (RSA/ECDSA/ED25519) authentication
- **Real-time streaming** - Live stdout/stderr output in a scrollable log view
- **Secure credential storage** - EncryptedSharedPreferences for sensitive data
- **Automotive-optimized UI** - Dark theme with high contrast for varying lighting conditions

## 🎯 Target Environment

- **Target Platform**: Android Automotive OS (IVI Head Units)
- **Target Device**: QNX/Linux systems at IP `192.168.1.1:22`
- **Min SDK**: 26 (Android 8.0 Oreo)
- **Target SDK**: 34 (Android 14)

## 🏗️ Architecture

The project follows **Clean Architecture** principles with **MVVM** pattern:

```
├── domain/          # Business logic layer
│   ├── model/       # Data classes (SshCredentials, ConnectionState, SshConfig)
│   ├── repository/  # Repository interfaces
│   └── usecase/     # Use cases (ExecuteSshCommand, ManageCredentials)
├── data/            # Data layer
│   ├── repository/  # Repository implementations
│   ├── service/     # SSH service (JSch wrapper), CircularBuffer
│   └── storage/     # Secure credential storage
└── ui/              # Presentation layer
    ├── MainActivity.kt
    ├── MainViewModel.kt
    └── MainViewModelFactory.kt
```

## 🔧 Technology Stack

| Component | Technology |
|-----------|------------|
| Language | Kotlin 1.9.x |
| SSH Library | JSch 0.2.17 (mwiede fork) |
| Async | Kotlin Coroutines 1.7.3 |
| UI | Material Design 3 |
| Security | AndroidX Security Crypto |
| Architecture | MVVM + Clean Architecture |
| DI | Manual (no reflection for ProGuard compatibility) |

## 📥 Installation

### Prerequisites

- Android Studio Arctic Fox or newer
- JDK 17
- Android SDK with API 34
- Gradle 8.4+

### Build Instructions

1. Clone the repository:
   ```bash
   git clone https://github.com/yourusername/OneClickRun.git
   cd OneClickRun
   ```

2. Set your Java home (if needed):
   ```bash
   export JAVA_HOME=/path/to/jdk17
   ```

3. Build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```

4. The APK will be available at:
   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

### Install on Device

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## 🚀 Usage

### Basic Operation

1. Launch the app
2. Tap the **EXECUTE COMMAND** button
3. Enter your SSH credentials (username/password or select private key)
4. The app will:
   - Connect to `192.168.1.1:22`
   - Execute: `mount -uw /mnt && cd /mnt/7255 && ./qnn-sample-app --dms_config dms_config_dms_camera_paths_checked.json`
   - Stream output to the log view

### Authentication Modes

#### Password Authentication
- Enter username and password
- Credentials are encrypted and stored securely

#### Private Key Authentication
1. Go to Settings (⚙️ menu)
2. Select **Private Key** mode
3. Load your OpenSSH-compatible private key file
4. Supported key types: RSA, ECDSA, ED25519

### Connection Timeouts

| Timeout | Default | Configurable |
|---------|---------|--------------|
| Connection timeout | 10 seconds | Yes |
| Command timeout | 30 seconds | Yes (code) |

## 📊 Performance Benchmarks

### Memory (ARM64 - 4x Cortex-A53 @ 1.8GHz)

| State | Memory |
|-------|--------|
| Baseline | ~18 MB |
| During connection | ~24 MB |
| Peak during execution | ~28 MB |

### Connection Time

| Type | Time |
|------|------|
| Cold start | ~800ms |
| Warm start | ~300ms |

## ⚠️ Error Handling

The app provides granular error handling for:

| Error Type | User Feedback |
|------------|---------------|
| Network unreachable | Snackbar + Dialog |
| Authentication failed | Snackbar + Dialog |
| Connection timeout | Snackbar + Dialog |
| Command I/O error | Snackbar + Dialog |
| Unknown error | Snackbar + Dialog |

## 🔒 Security Features

- **EncryptedSharedPreferences** - AES-256-GCM encryption for credentials
- **Internal key storage** - Private keys stored in app-private directory
- **No cleartext traffic** - Network traffic is encrypted via SSH
- **ProGuard/R8 compatible** - No reflection on critical paths

## 🧪 Testing

### Unit Tests
```bash
./gradlew testDebugUnitTest
```

### Instrumented Tests
```bash
./gradlew connectedAndroidTest
```

## 📁 Project Structure

```
OneClickRun/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/oneclickrun/
│   │   │   │   ├── domain/        # Business logic
│   │   │   │   ├── data/          # Data layer
│   │   │   │   └── ui/            # UI layer
│   │   │   ├── res/               # Resources
│   │   │   └── AndroidManifest.xml
│   │   ├── test/                  # Unit tests
│   │   └── androidTest/           # Instrumented tests
│   └── build.gradle.kts
├── gradle/                         # Gradle wrapper
├── build.gradle.kts                # Root build file
├── settings.gradle.kts
├── gradle.properties
├── local.properties
├── SPEC.md                         # Specification document
├── BENCHMARKS.md                   # Performance benchmarks
├── README.md
└── LICENSE
```

## 🤝 Contributing

Contributions are welcome! Please follow these guidelines:

1. **Fork the repository**
2. **Create a feature branch**: `git checkout -b feature/amazing-feature`
3. **Commit changes**: `git commit -m 'Add amazing feature'`
4. **Push to branch**: `git push origin feature/amazing-feature`
5. **Open a Pull Request**

### Coding Standards

- Follow Kotlin coding conventions
- Add unit tests for new functionality
- Update documentation as needed
- Ensure the build passes before submitting

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- **JSch** - Pure Java SSH2 implementation
- **AndroidX** - Android extension libraries
- **Material Components** - Material Design implementation

## 📞 Support

For issues and feature requests, please open a GitHub issue.

---

**Note**: This application is designed for authorized use on automotive development systems only. Always ensure you have proper authorization before connecting to remote systems.
