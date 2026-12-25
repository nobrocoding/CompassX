# Security Policy

## Security Architecture

- **Offline-First & Local Processing:** CompassX processes all sensor, compass, spirit level, and optional location readings locally on your device—no data is sent to any backend server.
- **Minimal Permissions:** Location permission is optional and used exclusively for True North declination, coordinates, and elevation.
- **Local Preferences Only:** Settings and theme selections are stored locally via AndroidX DataStore Preferences with no cloud sync or third-party SDKs.

## Reporting a Vulnerability

If you discover a security vulnerability, **please do not open a public GitHub issue** with exploit details. Instead:

1. Use **GitHub Security Advisories** (**Security → Advisories → Report a vulnerability** on `nobrocoding/CompassX`), or
2. Contact the maintainer directly via GitHub (`@nobrocoding`).

Please include:
- A clear description of the issue and steps to reproduce it
- The affected CompassX version and Android version/device

We aim to acknowledge reports within **72 hours** and release a fix as soon as possible.
