# OmniVODs-TV agent instructions

## Relationship to OmniVODs

This repository (`Qwal-1/OmniVODs-TV`, local sibling `../omnivods`) is the **Android TV companion app** for [OmniVODs](https://github.com/Qwal-1/OmniVODs) (`https://omnivods.com/`).

It is intentionally a thin native Kotlin `WebView` + TV remote bridge wrapper:
- Appends `OmniVODsTV/1.0` to Android's native WebView User-Agent so the OmniVODs web app activates its opt-in TV mode (`isTvMode` in `../omnivods/web/src/context/TvModeContext.tsx`).
- Intercepts TV remote D-pad, media, and Bluetooth `MediaSession` events in `MainActivity.kt` and forwards them to JS via `window.__omnivodsTvKey(action, isRepeat)`.
- Exposes `window.OmniVODsTV` via `TvJsBridge.kt` (`setKeepScreenOn`, `setPlaybackState`, `exitApp`, `isTvApp`).
- Restricts WebView navigation to the configured OmniVODs host + allowed embed/auth hosts in `TvWebViewClients.kt`.

## Where changes belong

- **Web / TV UI, player bar, chat overlay, Live DGG, embed URLs, QR login**: edit `../omnivods` (`web/src/pages/TvHomePage.tsx`, `LiveDggPage.tsx`, `WatchPage.tsx`, `web/src/components/tv/*`, `web/src/lib/dggEmbed.ts`, `internal/api/live*.go`, `internal/auth/device.go`). Deploying OmniVODs updates the TV app immediately with **no APK reinstall**.
- **Native Android behavior**: edit this repo (`MainActivity.kt`, `TvJsBridge.kt`, `TvWebViewClients.kt`, Leanback manifest/icons, WebView domain allowlist). Requires rebuilding and reinstalling the APK.

## Building & local testing

Build via Docker (no host JDK/Android SDK required). With the legacy Docker builder (no BuildKit `--output`), build `--target builder` and copy the APK out:

```bash
# Production APK (defaults to https://omnivods.com/)
docker build --target builder -f Dockerfile.build -t omnivods-tv-builder .
docker run --rm --entrypoint sh -v "$PWD/build-out:/out" omnivods-tv-builder \
  -c "cp /src/app/build/outputs/apk/debug/app-debug.apk /out/omnivods-tv.apk"

# Local test APK pointing to a LAN OmniVODs instance
docker build --target builder -f Dockerfile.build \
  --build-arg OMNIVODS_URL=http://<LAN_IP>:8080/ \
  -t omnivods-tv-builder-local .
```

- Each fresh Docker container generates a new debug signing keystore, so switching between local/CI/release APKs may hit `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. Uninstall first: `adb uninstall com.omnivods.tv && adb install <apk>`.
- Local HTTP LAN testing triggers YouTube embed error `150` and Twitch `parent` mismatches because those providers require HTTPS origins; verify those against `https://omnivods.com/`.

## WebView & Shield TV gotchas

- **Never replace Android's native WebView UA with a desktop Linux UA** — doing so triggers Chromium GPU `CopySharedImage` failures (white screen) on Kick HLS playback on Nvidia Shield TV. Only append `OmniVODsTV/1.0`.
- Keep `getDefaultVideoPoster()` returning a 1×1 transparent bitmap in `TvWebViewClients.kt` so `<video>` elements never flash Android's blown-up default grey media icon while loading.
- Keep `MainActivity.kt`'s `MediaSession` `PlaybackState` synced via `setPlaybackState(isPlaying)` so Bluetooth headphone Play **and** Pause both work.
- Shield remotes do not emit `KeyEvent.repeatCount > 0` for `DPAD_CENTER`; long-press OK is handled by a 450 ms timer in `MainActivity.kt` dispatching `'long_select'`.

## Pushes and releases

Keep work local unless the user explicitly requests a commit, push, or release. Treat committing, pushing a branch, and publishing a release/tag as separate actions.
