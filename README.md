# Minimalist_launcher


A minimal, distraction-free Android launcher inspired by [Olauncher](https://github.com/tanujnotes/Olauncher).

## Features
- **Text-only Home Screen**: Clean clock & date with 1–8 configurable text-only app slots.
- **Searchable App Drawer**: Alphabetical list of installed & work-profile apps, with optional auto-keyboard and auto-launch on a single match.
- **Gestures**:
  - Swipe up: Open app drawer
  - Swipe down: Expand notification shade
  - Swipe left / right: Launch configurable quick apps (defaults to Camera / Phone)
  - Double-tap: Lock screen (via Accessibility Service)
  - Long-press home: Open Settings
- **App Management**: Long-press any app in the drawer to pin to home, rename, hide, view app info, or uninstall.
- **Customization**: Solid Black, Solid White, or Wallpaper themes, text size, alignment, status bar toggle, and hidden apps manager.

## Build
```bash
./gradlew assembleDebug
```
The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.
