# Architecture decisions

## Phase 1 foundation

- Persist onboarding completion and dark-theme preference with AndroidX DataStore Preferences.
- Use a small application container for dependency wiring; no dependency-injection framework is needed at this project size.
- Keep media selection on Android Photo Picker rather than requesting broad photo-library permissions.
- Disable Android backup so app data is not copied through platform backup flows.
- Keep enhancement behavior display-only until a separate, explicit export flow is designed; originals remain untouched.
- Keep the existing Android, Kotlin, and Compose versions to avoid unrelated platform upgrades.
