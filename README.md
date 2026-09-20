# DbMeter — Estimated Headphone Volume Meter

Cross-platform (Android, iOS, Desktop — WIP) app that estimates headphone
sound level in real time, built with Kotlin Multiplatform + Compose Multiplatform.

## ⚠️ Important: this is an estimate, not a measurement

No mobile OS gives apps access to a microphone inside your headphones, so no
app — including this one — can report a truly accurate, calibrated sound
pressure level (SPL) for arbitrary headphones. DbMeter estimates the level
from your device's system volume and a generic curve, with a manual
calibration slider you can nudge to roughly match your own ears/headphones.

This is not a substitute for a real calibrated sound level meter, hearing
protection equipment, or medical/occupational hearing safety guidance.

## Features
- Real-time estimated dB level for wired and Bluetooth headphones
- Color-coded safety zones (green/yellow/orange/red)
- Average, peak, and listening time for the current session
- Manual calibration offset, not tied to any specific headphone model

## Roadmap
- [ ] iOS support
- [ ] Desktop (macOS/Windows) support
- [ ] Persist calibration between launches
- [ ] Detect actual audio playback vs. just the app being open

## Building
Requires Android Studio with the Kotlin Multiplatform plugin.
1. Clone the repo
2. Open in Android Studio
3. Run the `androidApp` configuration on a device or emulator

## License
MIT — see [LICENSE](LICENSE)