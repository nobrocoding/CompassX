# Privacy Policy for CompassX

## 1. Overview

CompassX is a free, open-source, **offline-first** compass and spirit level for Android. Your privacy is central to the app: **CompassX processes all sensor and location readings locally on your device and does not collect, store, or transmit your personal data to any server.**

## 2. On-Device Data Processing

- **Local Sensor Processing:** Magnetometer, accelerometer, rotation, and inclinometer readings are processed strictly on-device in real time.
- **Local Preferences:** Theme choices, haptic settings, unit formats, and calibration offsets are stored locally on your device using AndroidX DataStore Preferences.
- **No Cloud or Servers:** CompassX does not use cloud sync, user accounts, or backend servers.

## 3. Data Collection & Analytics

- **Zero Telemetry:** CompassX contains **no** analytics SDKs, crash reporters, advertising networks, or tracking pixels.
- **No Accounts:** You do not need to sign up, log in, or provide an email address or phone number.

## 4. Permissions & Features

- **Location (Optional):** Requested solely on-device to compute **True North** geomagnetic declination, display live **Coordinates** (`DMS`/`DEC`), and read **Elevation**. If denied or when GPS signal is too low, CompassX automatically cuts off GPS-dependent features and falls back to **Magnetic North**.
- **Vibration / Haptics:** Used locally for tactile bezel detents and calibration feedback.
- **Copy Coordinates:** Only copies coordinates to your clipboard when you explicitly tap to copy them.

## 5. Contact

If you have questions about this Privacy Policy, please open an issue at [github.com/nobrocoding/CompassX/issues](https://github.com/nobrocoding/CompassX/issues).
