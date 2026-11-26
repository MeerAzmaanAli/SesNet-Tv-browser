# SesNet TV Browser (`SesNet-Tv-browser`)

<p align="center">
  <strong>A lightweight, lightning-fast, privacy-first web browser built specifically for Android TV, Google TV, and TV streaming devices with full remote control navigation.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android%20TV%20%7C%20Google%20TV-blue.svg?style=flat-square" alt="Platform" />
  <img src="https://img.shields.io/badge/Min%20SDK-Android%207.0%20(API%2024)-green.svg?style=flat-square" alt="Min SDK" />
  <img src="https://img.shields.io/badge/APK%20Size-~1.8%20MB-success.svg?style=flat-square" alt="APK Size" />
  <img src="https://img.shields.io/badge/Architecture-Kotlin%20%2B%20Jetpack%20Compose-orange.svg?style=flat-square" alt="Architecture" />
  <img src="https://img.shields.io/badge/Telemetry-Zero%20Trackers-lightgrey.svg?style=flat-square" alt="Privacy" />
</p>

---

## 📺 Overview: What is SesNet?

**SesNet** is an open-source, ultra-lightweight web browser crafted exclusively for the 10-foot living room experience. Designed from the ground up for big screens, smart TVs, and streaming boxes, SesNet turns any standard television remote into an effortless navigation tool.

Unlike standard mobile browsers forced onto a TV screen, SesNet provides a tailored interface:
- **Zero Persistent Screen Clutter**: 100% immersive fullscreen web browsing with an intelligent auto-hiding overlay toolbar.
- **Hardware-Accelerated Virtual Cursor**: Move a fluid pointer at 60 fps using standard TV remote D-pad arrow keys.
- **Smart Edge Scrolling**: Natural, accelerating page scrolling when pushing against screen boundaries.
- **Ultra-Compact Footprint**: Less than **1.8 MB APK size**—won't clog low-storage TV devices.
- **Complete Remote Usability**: Every button, setting, dialog, and action is 100% operable with simple `D-pad`, `OK`, and `Back` controls.

---

## 🎯 Why SesNet Was Built

Browsing the web on Android TV has historically been a painful experience. Most existing TV browsers suffer from common fatal flaws:

1. **Mobile Browser Ports**: Most TV browsers are simply phone or tablet apps with an air-mouse wrapper slapped on top, resulting in tiny unreadable text, broken touch-only menus, and awkward navigation.
2. **Aggressive Bloatware & Sponsored Spam**: Many popular TV browsers have become bloated with intrusive ads, paid news feeds, sponsored home screens, uninvited push notifications, and even background cryptocurrency miners.
3. **Severe Memory Leaks & Crashes**: Living room devices (smart TVs, streaming sticks, TV boxes) often operate on limited hardware (1 GB to 2 GB RAM). Multi-tab hoarding and heavy browser frameworks frequently cause out-of-memory crashes and frozen screens.
4. **Poor Remote Control Support**: Selecting a tiny hyperlink on a remote control shouldn't require shaking a motion controller or guessing spatial focus leaps.

### **The SesNet Solution**
SesNet was built to restore simplicity, speed, and privacy to big-screen browsing:
- **Clean & Distraction-Free**: Clean Leanback home grid with customizable Quick Access tiles and zero sponsored junk.
- **Optimized for TV Hardware**: Strict memory capping, background webview idle disposal, and zero per-frame CPU allocations guarantee zero stutter or jank even on low-end 1080p and 4K TV processors.
- **Zero Trackers, Zero Telemetry**: Absolutely no advertising SDKs, analytics tracking, or user data collection.

---

## ✨ Key Features

### 🎮 Hardware-Accelerated Virtual Pointer (Pointer Mode)
- **Fluid 60 FPS Cursor**: Virtual pointer driven directly on Android's `Choreographer` with zero Compose recomposition overhead.
- **Ease-Out Quadratic Acceleration**: Natural acceleration ramp (~600 ms) allowing both microscopic link targeting and sweeping cross-screen traversal.
- **Zero Idle CPU Drain**: Cursor engine shuts down completely when no directional keys are held (0 idle wakeups).

### 🔀 Dual Input Navigation: Pointer & Focus Modes
- **Pointer Mode (Default)**: Freeform virtual mouse controlled via D-pad arrows and OK click.
- **Focus Mode**: Native spatial TV navigation that jumps focus directly between clickable HTML links, input boxes, and buttons.
- Toggle between modes at any time with a single click in the top menu bar.

### 📜 Smart Edge-Scroll with Acceleration
- Seamlessly scroll web pages by moving the cursor to the screen border and holding.
- Automatically ramps up scrolling speed for reading long articles and forums.
- Hardware channel keys (`Channel Up` / `Channel Down` or `Page Up` / `Page Down`) supported for rapid page-by-page scrolling.

### 🛡️ Smart Topbar Edge-Hover with Zero-Scroll Gating
- Access navigation controls (Back, Forward, Refresh, Home, URL/Search, Zoom, User-Agent, Downloads, Settings) by hovering at the top edge.
- **Intelligent Zero-Scroll Gating**: The top bar *never* opens accidentally while you are scrolling up through a webpage. It only activates when the page is at the very top (`scrollY == 0`) and the cursor hovers for 1.2 seconds.
- **Safe Dismissal Cooldown**: Dismissing the toolbar automatically repositions the cursor below the top zone and engages a 2-second cooldown to eliminate accidental re-trigger loops.

### 📥 Built-in Download Manager & File Opener
- Clean download confirmation dialog with filename sanitization.
- Non-intrusive floating HUD notifications showing download progress and completion.
- Files are saved directly to public device storage (`/sdcard/Download`), accessible by standard TV file managers.
- Built-in **Open / Open in app** action launches downloaded PDFs, APKs, images, and videos in default TV applications via secure Android `FileProvider`.

### 📌 Customizable Quick Access Home Screen
- Large 3-column TV grid optimized for 10-foot viewing distances.
- Dynamic high-contrast colored fallback icons based on site hostname origins.
- Add and edit tiles with automatic URL normalization (e.g. typing `reddit.com` automatically normalizes to `https://reddit.com`).
- Move / Reorder mode for arranging your favorite websites.
- Full TalkBack screen reader accessibility support with custom accessibility actions.

### 🎬 HTML5 Fullscreen Video & Native App Handoff
- Automatic detection of HTML5 video elements with clean fullscreen playback and remote media key routing (`Play`, `Pause`, `Rewind`, `Fast-Forward`).
- **Native App Handoff**: Automatically detects streaming services (such as YouTube or Netflix) and offers one-click launch into dedicated native TV apps for 4K / HDR / DRM playback.

### 🔍 Site-Specific Controls (Zoom & User-Agent)
- **Per-Site Zoom Memory**: Cycle between 50% and 300% zoom levels; preferences are automatically remembered per origin.
- **User-Agent Switching**: Toggle between Auto, TV, Desktop, and Mobile modes on the fly to force modern websites into their most readable layout.

---

## 🚫 Intentionally Out of Scope (By Design)

SesNet is intentionally lean and focused. To maintain peak performance and absolute privacy on TV hardware, the following features are deliberately excluded:

| Feature Kept Out of Scope | Technical & Practical Rationale |
|---|---|
| **Multi-Tab Hoarding / Tab Bar** | TV remotes lack mouse drag-and-drop. Multiple open web views consume 200MB–600MB of RAM each, which swiftly triggers Android's Low Memory Killer (LMK) on 1GB–2GB TV sticks. SesNet uses a focused single-window flow with fast Back/Forward history. |
| **Sponsored Content & News Feeds** | Many TV browsers monetise by bombarding users with clickbait headlines, weather widgets, and ad banners. SesNet will never include third-party feed SDKs or ads. |
| **JavaScript Interface Bridges (`addJavascriptInterface`)** | Overriding web security bridges opens severe remote code execution (RCE) vectors. SesNet enforces strict scheme sandboxing (`http`/`https` only) and zero JavaScript bridges. |
| **Camera & Microphone WebRTC Streaming** | Exposing TV webcams to arbitrary web pages poses major privacy and platform security risks in living room environments. |
| **Mandatory Cloud Accounts / Sync** | SesNet requires zero sign-in, zero email accounts, and zero cloud tracking. Your bookmarks, settings, and cookies live exclusively on your device. |

---

## 🎮 TV Remote Navigation Cheat Sheet

| Button | Context | Action |
|---|---|---|
| **D-pad Arrows** | Home Screen | Navigate focus between search bar and Quick Access tiles |
| **OK / Center (Short)** | Home Screen | Open selected tile or focus search field |
| **OK / Center (Hold 500ms)** | Home Screen | Open Tile Menu (Edit URL, Move Position, Delete) |
| **D-pad Arrows** | Browser (Pointer) | Move virtual cursor smoothly with acceleration |
| **OK / Center** | Browser (Pointer) | Click link or web control under the cursor |
| **D-pad Arrows** | Browser (Focus) | Jump spatial focus between HTML links and inputs |
| **Back Button** | Anywhere | **Hierarchical Back Chain**: Dismiss keyboard → Dismiss dialog → Close topbar → Navigate web history → Return to Home → Double-press to exit guard |
| **Menu Button** | Web Browser | Instantly toggle the floating top toolbar |
| **Channel Up / Down** | Web Browser | Page Up / Page Down scroll |
| **Media Keys** | Fullscreen Video | Play, Pause, Rewind, Fast-Forward |

---

## 🛠️ Architecture & Tech Stack

SesNet is engineered following modern Android architecture guidelines:

- **Language**: 100% Kotlin
- **UI Framework**: Jetpack Compose for TV (`androidx.tv.material3`) + hardware-accelerated Canvas views
- **Web Engine**: Android System WebView with Chromium multi-process isolation and Safe Browsing enabled
- **Input System**: Pure mathematical cursor modeling with zero-allocation buffers (`CursorEngine` + `CursorMath`)
- **Persistence**: Encrypted Jetpack DataStore with debounced atomic disk writes (zero main-thread I/O)
- **Dependency Footprint**: Zero external analytics or advertising dependencies; strictly verified against a minimal dependency allowlist.

---

## 📦 Installation & Setup

SesNet is distributed as a universal standalone signed APK requiring no Google Play Services.

### Method 0: Via phone
1. download sesnet apk from github releases
2. download file sharing app such as "send file to tv" from play store in both tv and mobile
3. connect both tv and phone with same WiFi
4. send the apk file to tv using sharing app

### Method 1: Via ADB (Wireless or USB)
```bash
# Connect to your Android TV's IP address (enable Wireless Debugging in Developer Options)
adb connect <TV_IP_ADDRESS>:5555

# Install the universal release APK
adb install -r app-release.apk

# Launch the app
adb shell am start -n com.sesbyte.sesnet/.app.MainActivity
```

### Method 2: Via USB Flash Drive
1. Download `app-release.apk` from the [Releases](https://github.com/your-username/SesNet-Tv-browser/releases) tab.
2. Copy the APK file to a FAT32/exFAT formatted USB thumb drive.
3. Plug the drive into your Android TV or TV Box.
4. Open your TV file manager (e.g., File Commander or AnExplorer), select the APK, and choose **Install**.

### Method 3: Via "Downloader" App
1. Install the free **Downloader by AFTVnews** app from the Google TV / Android TV Play Store.
2. Enter the direct download link to the published `app-release.apk`.
3. Download and click **Install**.


---

## 🏗️ Building from Source

### Prerequisites
- JDK 17 or higher
- Android SDK (API 34 compile SDK, min SDK 24)
- Gradle 8.13+ (included via wrapper)

### Build Steps
```bash
# Clone the repository
git clone https://github.com/your-username/SesNet-Tv-browser.git
cd SesNet-Tv-browser

# Run all automated quality gates (code rules, dependencies, lint, unit tests)
powershell -File scripts/run-all-gates.ps1
# (or ./scripts/run-all-gates.sh on Linux/macOS)

# Build signed release APK
powershell -File scripts/build-release.ps1
# (or ./scripts/build-release.sh on Linux/macOS)
```

The output signed artifact will be generated at:
`app/build/outputs/apk/release/app-release.apk`

---

## 🔒 Security & Privacy

- **Zero Tracking**: SesNet contains no analytics tracking, crash beacons, or ad SDKs.
- **Restricted Permissions**: Only `INTERNET`, `ACCESS_NETWORK_STATE`, and optional `RECORD_AUDIO` (for voice search) are requested. No broad storage or location permissions are needed.
- **Sandboxed File Access**: Web pages cannot access local file paths (`allowFileAccess = false`, `allowContentAccess = false`).
- **Encrypted Storage**: Cache and cookies can be wiped completely at any time from Settings or automatically on exit.

---

## 📄 License

This software is provided for personal, educational, and non-commercial use only. Commercial use, redistribution for profit, or bundling with commercial products is strictly prohibited without prior written permission from the author.
