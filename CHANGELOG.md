# Changelog

All notable changes to **SesNet TV Browser** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.1.0] - 2026-12-03

### Added
- **Anchored 4-Way Scroll Lock Mode**: Hover the pointer cursor over any scrollable panel/`<div>` and **hold `OK` for 0.5 s** (or click **Scroll** in the top Overlay Toolbar) to lock the cursor in place and scroll vertically and horizontally (`Up`, `Down`, `Left`, `Right`) inside that container.
- **4-Way Scroll Reticle Visual**: `CursorView` switches to a high-contrast 4-way scroll reticle (`⇕⇔`) while Scroll Lock is active, paired with a polite status badge.
- **Back-Key Scroll Unlock**: Pressing `Back` while Scroll Lock is active cleanly unlocks back to normal pointer movement without navigating backward in WebView history.
- **Updated Key Legend**: Added Scroll Lock instructions (`Hold OK 0.5s` / `Back unlocks`) to `KeyLegendDialog`.

### Changed
- **Buffered OK Click**: Short-tapping `OK` (< 0.5 s) injects a clean click while holding `OK` (>= 0.5 s) activates Scroll Lock without triggering unintended WebView text selection or context menus.
- **Hardware Key-Repeat Safety**: Ignored `OK` key-repeat events while Scroll Lock is active so holding `OK` never immediately unlocks Scroll Lock.
- **Release Script**: `scripts/build-release.ps1` now cleans old APKs before building and names the output dynamically (`sesnet-v<versionName>.apk`).

---

## [1.0.0] - 2026-11-26

### Added
- **Hardware-Accelerated TV Pointer & Edge Scroll**: `Choreographer`-driven virtual mouse cursor with ease-out acceleration and screen-edge scrolling.
- **Home Screen & Quick Access Grid**: Adaptive TV grid with seeded tiles, custom favicons, add/edit/delete/reorder controls, and search/URL resolution.
- **Floating Overlay Toolbar**: Non-resizing top toolbar (Menu key or top-edge hold at scroll zero) with navigation controls, URL/voice search, zoom, per-site User-Agent switcher, Quick Access pinning, and Settings.
- **Native TV App Handoff & Downloads**: Optional handoff for YouTube/Netflix TV apps, plus built-in download confirmation, progress HUD, and file viewer.
- **Privacy & Resilience**: Persistent cookies/storage, per-site data clearing, clear-on-exit, Safe Browsing, crash recovery, and zero analytics/tracking.
