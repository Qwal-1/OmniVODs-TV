# OmniVODs TV

Android TV companion app for [OmniVODs](https://omnivods.com) ([Qwal-1/OmniVODs](https://github.com/Qwal-1/OmniVODs)) — watch Destiny YouTube & Kick VODs with synced DGG chat, or watch Live DGG with community embeds, designed from the ground up for TV remotes.

Works on **Nvidia Shield TV**, **Chromecast with Google TV**, **Google TV Streamer**, **Android TV smart TVs** (Sony, TCL, Hisense, etc.), and **Amazon Fire TV**.

## Screenshots

| TV VOD Library |
| :---: |
| ![OmniVODs TV Library](docs/screenshots/tv-library.png) |

| Transparent Chat Overlay & Player Bar | Live DGG Chat & Community Embeds |
| :---: | :---: |
| ![OmniVODs TV Watch Overlay](docs/screenshots/tv-watch.png) | ![OmniVODs TV Live DGG](docs/screenshots/tv-live.png) |

## Features

- **TV-first interface**: D-pad navigation across the VOD library, search, filters, LWOD chapters, and Custom VODs (with optional start date/time)
- **SmartTube-style player controls**: Compact button bar, seek bar with chapter marks, skips that start at once and add up, chapter skipping, and Bluetooth headphone play/pause
- **S0undTV-style transparent chat overlay**: Side-by-side or transparent overlay snapped to any of the 8 screen edges/corners with live size, width/height, and background opacity editing
- **Live DGG mode**: Native live DGG chat (with emotes & flairs) alongside DGG's live/hosted/recommended embeds (Kick, YouTube, Twitch, Linkers, AngelThump, Rumble, Vimeo, Odysee, Facebook) or **Chat Only**
- **QR code login**: Sign in with Destiny.gg, Discord, or Google from your phone — no typing passwords on a TV remote
- **In-app updates**: Automatically checks for new releases and updates in one click inside the app

---

## Installation

> **Direct APK link (always latest):** `https://omnivods.com/tv.apk`  
> **GitHub Releases:** [github.com/Qwal-1/OmniVODs-TV/releases/latest](https://github.com/Qwal-1/OmniVODs-TV/releases/latest)

### Method 1: Downloader App (Easiest — No PC or Phone Needed)

This is the same method used for SmartTube and takes about 1 minute.

1. **Install Downloader on your TV:**
   - Open the **Google Play Store** (or Amazon Appstore on Fire TV) on your TV.
   - Search for **Downloader by AFTVnews** (orange icon) and install it.
2. **Allow Downloader to install apps** *(one-time setup — you can also do this when prompted in step 4)*:
   - **Nvidia Shield / Android TV:** `Settings → Device Preferences → Security & restrictions → Unknown sources → Downloader → ON`
   - **Google TV / Chromecast:** `Settings → Apps → Security & restrictions → Unknown sources → Downloader → ON`
   - **Fire TV:** `Settings → My Fire TV → Developer options → Install unknown apps → Downloader → ON` *(if Developer options is hidden, go to `My Fire TV → About` and click your device name 7 times)*
3. **Download OmniVODs TV:**
   - Open **Downloader** and click the URL bar on the Home tab.
   - Type **`omnivods.com/tv.apk`** and select **Go**.
   - Downloader will automatically download `omnivods-tv.apk` (~3.4 MB) and open the Android installer.
4. **Install:**
   - Select **Install** when prompted (if Android asks for permission first, select **Settings**, toggle **Downloader ON**, press **Back**, then select **Install**).
   - Once finished, select **Open** (or **Done → Delete** to remove the downloaded APK file from Downloader's folder).

---

### Method 2: From an Android Phone (Send Files to TV)

1. Install **Send Files to TV** on both your Android phone and your Android TV (from the Play Store).
2. On your phone, download the latest APK from [`https://omnivods.com/tv.apk`](https://omnivods.com/tv.apk).
3. Open **Send Files to TV** on your TV and select **Receive**.
4. Open **Send Files to TV** on your phone, select **Send**, pick `omnivods-tv.apk`, and choose your TV.
5. On your TV, open a file manager (e.g. **X-plore** or **FX File Explorer**), go to `Downloads`, click `omnivods-tv.apk`, and select **Install**.

---

### Method 3: USB Drive

1. Download [`https://omnivods.com/tv.apk`](https://omnivods.com/tv.apk) onto a USB flash drive.
2. Plug the USB drive into your TV / Shield.
3. Open any TV file manager app, navigate to the USB drive, click `omnivods-tv.apk`, and select **Install**.

---

### Method 4: ADB from a Computer (Power Users)

1. Enable **Developer options** on your TV (`Settings → Device Preferences / System → About → Build` — click **Build** 7 times).
2. Enable **Network debugging** (or **USB debugging**) under `Settings → Developer options`.
3. Download `omnivods-tv.apk` from [`https://omnivods.com/tv.apk`](https://omnivods.com/tv.apk), then run:

```bash
adb connect <TV_IP>:5555
adb install -r omnivods-tv.apk
```

*(Accept the "Allow USB debugging?" prompt on your TV screen if shown.)*

---

## Updating the App

Once installed (v0.0.2+), **you don't need to sideload updates manually**:

1. OmniVODs TV checks GitHub Releases automatically on launch.
2. When a new version is available, **Update App** appears at the top of the left sidebar.
3. Select **Update App → Install** — the app downloads the update with a progress bar and opens Android TV's **Update** prompt.
4. *(First in-app update only)* Android TV will ask you to allow **"Install unknown apps"** for **OmniVODs TV** — toggle it **ON**, press **Back**, and click **Install** again.

> **Note:** Most UI, player, chat overlay, and Live DGG improvements are served live from `omnivods.com` and appear automatically without even needing an app update.

---

## Signing In (Optional)

Sign in to sync your watch progress and chat preferences across desktop, mobile, and TV:

1. In the TV left sidebar, select **Account → Sign In**.
2. Scan the QR code with your phone (or visit the short URL shown on screen).
3. Approve with **Destiny.gg**, **Discord**, or **Google** — your TV signs in automatically within a few seconds.

---

## Remote Controls

### Library
| Remote Button | Action |
| --- | --- |
| `D-pad` | Navigate left sidebar and VOD grid |
| `OK / Center` | Open VOD / select item |
| `Long-press OK` or `Menu` | Open VOD options (Play on YouTube/Kick, Chapters, Mark Watched, Reset Progress) |
| `Back` | Return to sidebar, or press twice to exit app |

### VOD Player
| Remote Button | Action |
| --- | --- |
| `OK / Center` | Open / interact with player bar |
| `Play / Pause` (or Bluetooth headphones) | Play / Pause without opening the bar |
| `Left` / `Right` | Skip `-10s` / `+10s` (press again to add up, hold to go faster). On the seek bar: `15s` |
| `Up` / `Down` | Open the player bar on the seek bar / on the buttons, then move between the two |
| `Back` | Close drawer/bar, or return to library |

### Modify Chat (Overlay Mode)
| Remote Button | Action |
| --- | --- |
| `Left` / `Right` | Cycle through all 8 screen edge/corner positions |
| `Up` / `Down` | Scale chat height (1 line up to full height) |
| `OK / Center` | Toggle precise **Height & Width** mode (`◀/▶` Width, `▲/▼` Height) |
| `Menu` | Cycle overlay background opacity |
| `Back` | Finish editing |

---

## Troubleshooting & Bug Reports

- **Report a bug from your TV:** Open **Report Bug** in the TV left sidebar and scan the QR code with your phone, or open an issue at [github.com/Qwal-1/OmniVODs-TV/issues](https://github.com/Qwal-1/OmniVODs-TV/issues).
- **"App not installed" / signature mismatch when upgrading from `v0.0.1`:** `v0.0.1` used a debug keystore while `v0.0.2+` uses a persistent release signing key. Uninstall `v0.0.1` once and install `v0.0.2` — all future updates will install cleanly over each other.

---

## Building from Source

### Docker (no host JDK or Android SDK required)

```bash
docker build -f Dockerfile.build --target builder -t omnivods-tv-builder .
mkdir -p build-out
docker run --rm --entrypoint sh -v "$PWD/build-out:/out" omnivods-tv-builder \
  -c "cp /src/app/build/outputs/apk/debug/app-debug.apk /out/omnivods-tv-debug.apk"
```

To point a dev APK at a local LAN instance of `omnivods`:

```bash
docker build -f Dockerfile.build --target builder \
  --build-arg OMNIVODS_URL=http://192.168.1.50:8080/ \
  -t omnivods-tv-builder-local .
```

### GitHub Actions

Pushing a `v*` tag (or triggering the workflow manually) builds a signed release APK and attaches it to the GitHub Release.
