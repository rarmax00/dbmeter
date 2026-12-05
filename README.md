# dB Meter

Free, open-source Android app (Kotlin Multiplatform + Compose) that estimates how loud your headphones are and tracks your weekly safe-listening allowance.

> **It is an estimate, not a measurement.** No phone can measure the sound inside your ear. Use it as a guide, not as a medical device.

## Features
- Live level (dB SPL estimate) for wired, USB-C and Bluetooth headphones, with a smooth gauge and a peak marker
- Weekly safe-listening allowance per WHO/ITU-T H.870 (100% = 80 dB(A) for 40 h/week, 3 dB exchange rate), 7-day history and warnings at 80% and 100%
- Background measuring (foreground service), so listening is counted with the app closed
- Built-in headphone database with smart offline search, optional one-tap update from this repository
- Your own headphone profiles, light/dark theme, Ukrainian and English UI, interface scale

## How the estimate works
`level = ceiling + sensitivity offset + volume attenuation + (signal - test signal)`
- **Signal:** the real RMS of what is playing (Android `Visualizer`), relative to the EN 50332 test signal (-10 dBFS)
- **Volume:** the real attenuation Android reports for the output device
- **Ceiling:** 100 dB(A) at maximum volume (EN 50332). Wired headphones are corrected by their published sensitivity (dB/V against 116.5 dB/V, i.e. 150 mV gives 100 dB(A)). Wireless ones use the ceiling, because their amplifier is unknown
- No hand-tuned constants: every term is measured on the phone or comes from a standard or a datasheet

Accuracy is a few dB for known wired models and can be about 10 dB for wireless ones (usually an overestimate). A-weighting is not applied.

## Privacy
No accounts, no analytics, no ads. Everything stays on the device. The only network request is the optional "Update database" button, which downloads `reference_headphones.json` from this repository.
Permissions: microphone (Android requires it to read the playback level; the app never records audio), nearby devices (Bluetooth names), notifications.

## Build
Android Studio (latest). Open the project and run `androidApp`.
Tests: `./gradlew :shared:testAndroidHostTest`

## Headphone database
`androidApp/src/main/assets/reference_headphones.json`. Contributions are welcome, see [CONTRIBUTING.md](CONTRIBUTING.md).

## Status
Android works. iOS (no public API for the live signal) and desktop are planned.

## License
MIT
