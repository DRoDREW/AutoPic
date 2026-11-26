# AutoPic
AutoPic is a privacy-first Android photo app prototype focused on three core capabilities:
- non-destructive photo previews without modifying originals
- local browsing and filename search for photos selected by the user
- a safe assistant that proposes actions instead of acting on its own

## Current implementation
This repository now contains an Android app scaffold built with Jetpack Compose. It includes:
- a gallery/library view
- a search experience
- an assistant tab with safe suggestions
- settings and privacy information
- Android Photo Picker selection for up to 30 images per selection
- local filename search over selected photos
- a display-only brightness preview with strength control and reset

The current enhancement screen does not save or export a copy. Search is limited to selected photo filenames; visual search, OCR, persistent indexing, and assistant tools are not implemented yet. Selected photo references are held in memory for the current app session.

## Run locally
1. Install JDK 21.
2. Ensure Android SDK is available at `C:\Android\Sdk`.
3. From the project root, run:
   `./gradlew.bat assembleDebug`

## Notes
The current project is a working debug-build foundation aligned to the design brief in the master prompt. It is intentionally privacy-focused and keeps the assistant in proposal-only mode.
