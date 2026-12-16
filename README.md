# dB Meter — Headphone Sound Pressure & Safe Listening Monitor

An Android application built with Kotlin Multiplatform and Jetpack Compose that estimates real-time sound pressure levels (dB SPL) in headphones and tracks weekly noise exposure according to **ITU-T H.870 / WHO** safe listening guidelines.

## Screenshots

| Live Meter | Headphone Profiles | Weekly Dose | Settings |
| :---: | :---: | :---: | :---: |
| ![Meter](docs/screenshots/meter.png) | ![Profiles](docs/screenshots/profiles.png) | ![Dose](docs/screenshots/dose.png) | ![Settings](docs/screenshots/settings.png) |

## How Sound Estimation Works

Instead of relying on arbitrary user calibration sliders, **dB Meter** calculates estimated acoustic output from physical electro-acoustic parameters:
- **Headphone Specifications:** Sensitivity ($\text{dB/mW}$ or $\text{dB/V}$) and nominal impedance ($\Omega$) from a built-in reference database or custom user profiles.
- **System Output Attenuation:** Real-time media stream volume attenuation from Android `AudioManager`.
- **Signal RMS Analysis:** Live audio signal level monitoring via Android `Visualizer` / audio session capture when permitted by the playback source.
- **Exposure Accumulation (ITU-T H.870):** Energy-based weekly sound dose tracking with an $80\text{ dB}$ reference limit ($40\text{ hours/week}$) and a $3\text{ dB}$ exchange rate.

## Features

- **Real-Time Level Gauge:** Smooth 120 Hz canvas-rendered dB SPL meter with live peak hold and safety zone indicators.
- **Headphone Profile Matching:** Built-in searchable database of wired and wireless headphones (`reference_headphones.json` with remote updates) plus automatic device-to-profile mapping for Bluetooth, USB-C, and 3.5 mm outputs.
- **Weekly Safe Listening Dose:** 7-day rolling exposure chart, remaining safe listening time estimate at current volume, and threshold alerts.
- **Background Monitoring Service:** Battery-aware Foreground Service that tracks active playback only and releases CPU wake locks when audio is paused.
- **Localization & Customization:** Full support for English and Ukrainian, Light/Dark/System themes, and adjustable UI scale.

## Download

Download the latest signed APK from the [GitHub Releases](https://github.com/rarmax00/dbmeter/releases/latest) page.

## Build from Source

```bash
git clone [https://github.com/rarmax00/dbmeter.git](https://github.com/rarmax00/dbmeter.git)
cd dbmeter
./gradlew assembleDebug
