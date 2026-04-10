# OneClickRun - Automotive SSH Command Executor

## Project Overview

**Project Name:** OneClickRun
**Type:** Android Automotive OS Application
**Core Functionality:** Single-button SSH command executor for embedded automotive environments, targeting QNX/Linux head units with secure credential management and real-time output streaming.

---

## Technology Stack & Choices

### Framework & Language
- **Language:** Kotlin 1.9.x
- **Min SDK:** 26 (Android 8.0 Oreo - covers most automotive IVI systems)
- **Target SDK:** 34 (Android 14)
- **Compile SDK:** 34

### Key Libraries/Dependencies
| Library | Version | Purpose |
|---------|---------|---------|
| JSch | 0.2.17 | SSH-2 protocol implementation |
| Kotlin Coroutines | 1.7.3 | Background worker threads |
| AndroidX Core KTX | 1.12.0 | Kotlin extensions |
| Material Components | 1.11.0 | Material Design UI |
| AndroidX Security Crypto | 1.1.0-alpha06 | Encrypted SharedPreferences |
| AndroidX Lifecycle | 2.7.0 | ViewModel, LiveData |
| JUnit | 4.13.2 | Unit testing |
| MockK | 1.13.8 | Kotlin mocking for tests |
| AndroidX Test | 1.5.0 | Instrumented tests |

### State Management
- **Pattern:** MVVM with LiveData
- **Repository Pattern:** SSH connection repository abstraction
- **DI:** Manual dependency injection (no reflection-based DI for ProGuard compatibility)

### Architecture Pattern
- **Clean Architecture** with 3 layers:
  - **Presentation Layer:** Activities, ViewModels, UI state
  - **Domain Layer:** Use cases, business logic interfaces
  - **Data Layer:** SSH service implementation, credential storage

---

## Feature List

### Core Features
1. **Single Action Button** - Prominent Material Design button to trigger SSH command execution
2. **SSH-2 Connection** - JSch-based connection to 192.168.1.1:22
3. **Dual Authentication Modes:**
   - Username/password via EncryptedSharedPreferences
   - Private key (RSA/ECDSA/ED25519) from internal storage or raw resource
4. **Runtime Auth Mode Switching** - Toggle between password and key-based auth
5. **Command Execution** - Execute: `mount -uw /mnt && cd /mnt/7255 && ./qnn-sample-app --dms_config dms_config_dms_camera_paths_checked.json`
6. **Real-time Output Streaming** - Concurrent stdout/stderr capture and display
7. **Thread-safe Circular Buffer** - 4 kB max capacity for log storage
8. **Scrollable Log Display** - TextView showing streamed output

### Error Handling
9. **Network Error Detection** - Network unreachable, host unreachable
10. **Authentication Failure Handling** - Invalid credentials, key parse errors
11. **Timeout Handling** - 30s command timeout, 10s connection timeout
12. **I/O Error Handling** - Stream read/write failures
13. **User Notifications** - Snackbar for recoverable, Dialog for fatal errors

### Security & Permissions
14. **INTERNET Permission** - Declared in manifest, runtime request for API ≥ 23
15. **Secure Credential Storage** - EncryptedSharedPreferences for passwords
16. **Private Key Security** - Keys stored in app-internal storage, not accessible externally

### Testing & Build
17. **Unit Tests** - SSH layer with mocked JSch
18. **Instrumented Tests** - UI thread safety verification
19. **ProGuard/R8 Compatibility** - No reflection on critical paths
20. **Memory/CPU Benchmarks** - Documented ARM64 performance metrics

---

## UI/UX Design Direction

### Overall Visual Style
- **Material Design 3** with automotive-optimized contrast ratios
- **Dark theme by default** (reduces glare in vehicle cabins)
- **High contrast text** for readability in varying lighting conditions
- **Minimalist interface** - Single purpose, distraction-free

### Color Scheme
- **Primary:** #1976D2 (Blue 700) - Professional, automotive-appropriate
- **Secondary:** #26A69A (Teal 400) - Success/connected states
- **Error:** #D32F2F (Red 700) - Error states
- **Background:** #121212 (Dark) - Low glare
- **Surface:** #1E1E1E (Dark elevated)
- **On Primary:** #FFFFFF

### Layout Approach
- **Single-screen interface** with vertical layout
- **Button:** Large, centered, prominent (72dp height minimum per automotive guidelines)
- **Log output:** Below button, expandable to fill remaining space
- **Settings access:** Overflow menu for auth mode toggle and credential entry
- **Connection status:** Top app bar indicator

### Automotive Considerations
- **Large touch targets** (48dp minimum)
- **No gesture-only navigation** - All actions via visible buttons
- **No沉浸式 content** - Always visible controls
- **Fast focus transitions** - Minimize attention demand
