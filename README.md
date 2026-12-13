# OmniVODs TV

Lightweight Android TV companion app for [OmniVODs](https://omnivods.com) ([Qwal-1/OmniVODs](https://github.com/Qwal-1/OmniVODs)).

Loads the live `omnivods.com` deployment in a hardware-accelerated Android `WebView` with a custom `OmniVODsTV/1.0` User-Agent and native TV remote-key bridge (`window.OmniVodsTV`), enabling:

- Full D-pad spatial navigation across the VOD library, search, and filters
- Side-by-side Video + synchronized DGG Chat with 1-button fullscreen toggle (`Down`)
- TV Quick Menu (`Up` or `Menu`) for LWOD Chapters, Playback Speed, YouTube/Kick switching, Chat Delay nudges, and Captions
- Phone-scanned QR-code login (supports Destiny.gg, Discord, and Google OAuth)

## Build the APK

### Option 1: Docker (no host JDK or Android SDK required)

```bash
docker build -f Dockerfile.build --target builder -t omnivods-tv-builder .
mkdir -p build-out
cid=$(docker create omnivods-tv-builder)
docker cp "$cid:/src/app/build/outputs/apk/debug/app-debug.apk" ./build-out/omnivods-tv-debug.apk
docker rm "$cid"
# Output: ./build-out/omnivods-tv-debug.apk
```

To point a dev APK at a local LAN instance of `omnivods`:

```bash
docker build -f Dockerfile.build --target builder \
  --build-arg OMNIVODS_URL=http://192.168.1.50:8080/ \
  -t omnivods-tv-builder .
```

### Option 2: GitHub Actions

Push to GitHub and download `omnivods-tv-debug` from the **Build Android TV APK** workflow artifacts.

## Sideload onto Android TV

Enable **Developer options → Network debugging** on your Android TV device, then:

```bash
adb connect <TV_IP>:5555
adb install -r build-out/omnivods-tv-debug.apk
```

## Remote Controls (Watch Screen)

| Remote Button | Action |
| --- | --- |
| `OK / Center` / `Play-Pause` | Play / Pause + show HUD |
| `Left` / `Right` (or `Rewind` / `FF`) | Seek `-10s` / `+10s` (hold for `±30s`) |
| `Up` / `Menu` | Open TV Quick Menu (Chapters, Speed, Source, Chat Sync, Captions) |
| `Down` | Toggle DGG Chat (Side-by-side ↔ Fullscreen video) |
| `Back` | Close Quick Menu, or return to VOD library |
