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

## Guide messages

The live guide uses **Kutchi-Gujarati-script prompts**. The phonetic readings below are approximate; the English column explains the intended instruction.

| On-screen message | Phonetic reading | Meaning and when it appears |
| --- | --- | --- |
| વોઇસ મેસેજ કરો છો તો ઝાલો | Voice message karo cho to jalo | “To make a voice message, hold.” The bottom prompt points to the microphone: keep holding it while speaking, then release when finished. It also stays visible during playback and alongside a red recording warning. |
| બોલો | Bolo | “Speak.” Appears in a large rounded yellow alert while recording, reminding the person to start talking straight away. |
| ધોળો મેસેજ બીજાનો છે | Dholo message bijano che | “The white message is the other person’s.” Identifies received voice messages in light mode. |
| કાળો મેસેજ બીજાનો છે | Kalo message bijano che | “The black message is the other person’s.” The equivalent received-message caption in dark mode. |
| હાંભળો તો ટ્રાયેંગલ દબાવો | Hambharo to triangle dabav | “To listen, press the triangle.” Appears underneath the received-message caption. A circle and arrow identify the Play triangle. It can also guide replaying a message or resuming one paused midway. |
| લીલો મેસેજ તમારો છે | Lilo message tamaro che | “The green message is yours.” Identifies the outgoing message group; it is information, not an instruction to tap those messages. |
| મેસેજ હરખું નથી થયું<br>ફરી કરો | Message harkhu nathi thayu. Fari karo. | “The message hasn’t come out properly. Try again.” A red warning above the latest outgoing voice note when its waveform looks almost flat. The note is outlined red and a red arrow points to the microphone. This is a visual estimate, not proof that the recording is silent. |
| બિન દબાવો | Bin dabav | “Press the bin.” Points to the actual bin button when a recording has become a locked or paused draft. The person deletes it themselves, then tries recording again. |
| આ દબાવો ↓ | Aa dabav | “Press this.” Points to a received voice message’s download control. |

### Chat list

| On-screen message | Phonetic reading | Meaning and when it appears |
| --- | --- | --- |
| કોને બોલુ છે? | Kone bolu che? | “Who do you want to talk to?” A full-width yellow strip over WhatsApp's New chat (+) button on the Chats list. It catches taps, so a new chat can't be started by accident. |
| નવો મેસેજ | Navo message | “New message.” A tag under the red outline drawn around unread chats. Neighbouring unread chats share one outline and one tag. |

### Fallback and preview messages

- **માઇક શોધો** — *Mic shodho*: “Find the microphone.” A fallback when the guide cannot locate a microphone target.
- **મોકલો** — *Moklo*: “Send.” A fallback for a recording draft where no bin control is available; the app does not send it automatically.
- **અવાજ વધારો ＋** — *Avaj vadharo*: “Turn the volume up.” Included in the preview gallery; automatic muted-volume prompting is not currently active in the live guide.

These explanations are for someone setting up the app. The live overlay shows the short script prompts, without English translations or phonetic text.

## Privacy

There are no personal chat screenshots, voice recordings, contact lists or research files in this repository or bundled app. The icon is the only raster image asset.

While a guide session is active, Android Accessibility reads the visible WhatsApp interface. On Android 14 or newer, temporary WhatsApp-window screenshots are analysed in memory to estimate waveform shape, playback state and bubble colour. The app does not save those screenshots or chat contents. Chat identification and detection state are held in memory.

The app requests neither microphone nor internet permission. It has no analytics or upload code. Android diagnostic logs include detection results, durations, coordinates and performance timings; they do not include message text or contact names. Android app backup is disabled.

This repository excludes APKs, signing keys, local build output, development screenshots and the original research material.

## Use

Install an APK built from the source and enable the Shikho Accessibility service in Android settings. On the phone the app is named **શીખો WhatsApp**: the Gujarati is readable for the person being helped, and typing "WhatsApp" in the app search finds it on an English keyboard. Opening Shikho starts the guide and opens the WhatsApp chat list. Returning through Recents shows its controls and preview gallery. Swiping Shikho away from Recents ends the guide session.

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

Android 14 or newer is required for the guide’s main detection features. The guide depends on WhatsApp view IDs and layout, so WhatsApp updates, unusual screen sizes or different interface languages may need adjustments. Accessibility access is powerful: review the source before enabling it.

This is an independent prototype, not affiliated with WhatsApp or Meta.
