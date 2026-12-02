# WhatsApp Shikho — Voice Message Guide

An experimental Android visual guide for using WhatsApp voice messages. Gujarati-script prompts, arrows and outlines appear over the real app. The wording is tailored for Kutchi speakers.

## What it does

- Points to received voice-note Play buttons and the reply microphone.
- Keeps the microphone prompt visible during playback and alongside flat-waveform warnings.
- Shows a rounded “બોલો” prompt during recording.
- Points to the bin for locked or paused recording drafts.
- Uses a red warning when the latest outgoing voice note appears to have an almost-flat waveform.
- Includes fictional preview scenes drawn in code.

Guidance is touch-through: the app does not tap, send, delete or record on your behalf. Waveform and played-state detection are visual heuristics and can be wrong.

## Privacy

There are no personal chat screenshots, voice recordings, contact lists or research files in this repository or bundled app. The icon is the only raster image asset.

While a guide session is active, Android Accessibility reads the visible WhatsApp interface. On Android 14 or newer, temporary WhatsApp-window screenshots are analysed in memory to estimate waveform shape, playback state and bubble colour. The app does not save those screenshots or chat contents. Chat identification and detection state are held in memory.

The app requests neither microphone nor internet permission. It has no analytics or upload code. Android diagnostic logs include detection results, durations, coordinates and performance timings; they do not include message text or contact names. Android app backup is disabled.

This repository excludes APKs, signing keys, local build output, development screenshots and the original research material.

## Use

Install an APK built from the source and enable the Shikho Accessibility service in Android settings. Opening Shikho starts the guide and opens the WhatsApp chat list. Returning through Recents shows its controls and preview gallery. Swiping Shikho away from Recents ends the guide session.

Live prompts use Gujarati script. Some setup and gallery labels are English.

## Build

Requirements: zsh, JDK 17, Android SDK platform 34, Android build tools 34.0.0, zip and standard command-line tools.

```sh
export ANDROID_HOME=/path/to/android-sdk
export JAVA_HOME=/path/to/jdk-17
./build.sh
```

Output: `build/WhatsAppGuide.apk`. The script creates a local development signing key under the ignored `build/` directory. Keep your own key private and preserve it if you want to install updates over your own builds. No signing key is distributed here. The included build script uses a development key password and is not a production signing workflow.

The default tool paths target Homebrew on macOS; set the environment variables above on other systems. `ANDROID_BUILD_TOOLS` can override the build-tools directory.

## Limitations

Android 8 or newer is the installation minimum. Screenshot-based detection requires Android 14 or newer. The guide depends on WhatsApp view IDs and layout, so WhatsApp updates, unusual screen sizes or different interface languages may need adjustments. Accessibility access is powerful: review the source before enabling it.

This is an independent prototype, not affiliated with WhatsApp or Meta.
