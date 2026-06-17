# Live Chat Translator

Live, on-device translation overlay for chat apps (WhatsApp, Snapchat,
Messenger, Telegram, etc.), built entirely with open-source tools.

The user explicitly grants permission once per platform; the app then
translates messages where the OS allows it, without sending chat
content to any third-party server.

## How it works, per platform

Different platforms expose very different capabilities to third-party
apps, so "live chat translator" means something slightly different on
each one. This is a constraint of how each OS is built (especially
iOS's sandboxing), not a design choice:

| Platform | Mechanism | What the user grants | Status |
|---|---|---|---|
| Android | Accessibility Service reads on-screen text from any allow-listed app; overlay draws translation on top | Accessibility permission + "Display over other apps" | Scaffolded |
| iOS | Custom Keyboard Extension (translate as you type) + Share Extension (translate a copied/selected message) | Keyboard enabled in Settings; one-time Share Sheet use | Planned next |
| Windows / Ubuntu (desktop) | Screen-region capture + OCR, or clipboard watcher | OS screen-recording consent (prompted natively) | Planned |
| Chrome extension | Content script reads DOM of web-based chat clients (WhatsApp Web, etc.) | Extension permission per-site | Planned |

Android is the only platform where automatic, "reads-the-whole-chat"
translation is technically possible, because only Android exposes a
permission that lets one app read another app's screen contents. iOS
does not allow this for any app, by design -- see `ios/README.md` once
added for the keyboard/share-extension approach used there instead.

## Architecture

A single Python translation engine is shared across every platform
that can embed or call Python, so translation logic is never
duplicated:

```
live-chat-translator/
├── core/                   # Shared Python translation engine (Argos Translate)
│   ├── translator_core/    # Framework-agnostic engine + optional FastAPI server
│   └── tests/
├── android/                 # Kotlin app; embeds core/ via Chaquopy (in-process, no network)
├── ios/                      # Swift app: keyboard extension + share extension (planned)
├── desktop/                  # PyQt6 app for Windows/Ubuntu (planned)
├── chrome-extension/         # Manifest V3 extension for web chat clients (planned)
└── docker/                   # Optional containerization of core/ for standalone use
```

### Why Argos Translate

[Argos Translate](https://github.com/argosopentech/argos-translate) is
fully open-source (MIT-licensed wrapper around OpenNMT models) and
runs entirely offline once language packages are downloaded -- no API
keys, no per-request cost, no usage caps, and no chat content ever
leaves the device. This matters a lot for a translator that's reading
people's private messages.

## Privacy posture

- No chat text is transmitted to any server. Translation runs
  on-device (Android, desktop) using locally installed language
  models.
- The Accessibility Service (Android) only reads text from an
  explicit allow-list of supported chat app package names -- see
  `android/app/src/main/res/xml/accessibility_service_config.xml`.
- All permissions are opt-in, explained in-app before being requested,
  and revocable at any time in system settings.

A full privacy policy will be added before any Play Store / App Store
submission, since both platforms require one for apps requesting
sensitive permissions like Accessibility Service.

## Getting started

### Core translation engine

```bash
cd core
pip install -r requirements.txt
pytest tests/
```

Optional local server (used by the desktop app, not by Android):

```bash
uvicorn translator_core.server:app --host 127.0.0.1 --port 8765
```

### Android

Open `android/` in Android Studio (Hedgehog or newer). Requires the
[Chaquopy](https://chaquo.com/chaquopy/) plugin, already wired in
`android/build.gradle.kts`, to embed the Python engine on-device.

```bash
cd android
./gradlew assembleDebug
```

## License

This project depends on the following open-source components:
- [Argos Translate](https://github.com/argosopentech/argos-translate) (MIT)
- [Chaquopy](https://chaquo.com/chaquopy/) (MIT) -- the Python-on-Android
  SDK; fully open-source and free for any use since v12.0.1.
- [FastAPI](https://github.com/tiangolo/fastapi) (MIT)

See `LICENSE` for this project's own license.
