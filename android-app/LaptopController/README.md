# LaptopController — Android App

## Build Instructions

### Requirements
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17
- Android SDK 34

### Build Steps
1. Open this folder in Android Studio
2. Let Gradle sync complete
3. Run on device or emulator (minSdk 26 / Android 8.0+)

### Important
- **Both phone and laptop must be on the same WiFi network**
- Start the Python server on your laptop first
- Enter the laptop's IP, port (8765), and token in the Setup screen

## App Screens
| Screen | Description |
|--------|-------------|
| **Setup** | Connect to server (IP + token) |
| **Dashboard** | Live CPU/RAM/Battery stats + quick nav tiles |
| **Trackpad** | Mouse control — 1-finger move, 2-finger scroll, tap/right-click |
| **Keyboard** | Type text + 29 keyboard shortcuts |
| **Media** | Play/Pause/Next/Prev + Volume |
| **More** | System stats, Power controls, Quick launch, Terminal |

## Package
`com.kapil.laptopctrl`
