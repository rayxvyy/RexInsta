# RexInsta

**RexInsta** is a modular, open-source Xposed/LSPosed enhancement suite for **Instagram on Android** (`com.instagram.android` 458.0.0+), built in Kotlin with **LuckyPray/DexKit** for version resilience and **AndroidX Media3** for media editing.

Works on **both Rooted (LSPosed)** and **Non-Rooted (LSPatch)** Android devices from a single APK.

---

## Installation

### Option 1 — Rooted Devices (LSPosed)
1. Download `RexInsta-v1.0.0-alpha.1.apk` from [Releases](https://github.com/rayxvyy/RexInsta/releases).
2. Install the APK on your device.
3. Open **LSPosed Manager** → **Modules** → enable **RexInsta**.
4. Ensure **`com.instagram.android`** is checked in the module scope.
5. Force-stop and reopen Instagram.
6. Open the **RexInsta** app (or **long-press the Search/Explore tab** inside Instagram) to configure features.

### Option 2 — Non-Rooted Devices (LSPatch)
1. Download `RexInsta-v1.0.0-alpha.1.apk` from [Releases](https://github.com/rayxvyy/RexInsta/releases) and install it.
2. Merge your Instagram `.apkm` split bundle into a single APK (using **AntiSplit-M** on Android or **APKEditor** on PC).
3. Embed **RexInsta** into the merged Instagram APK using **LSPatch Manager** (Local/Portable mode) or run the included helper script:
   ```powershell
   .\scripts\patch_nonroot.ps1 -ApkmPath .\instagram.apkm -ModuleApkPath .\RexInsta-v1.0.0-alpha.1.apk
   ```
4. Uninstall stock Instagram and install the patched APK.
5. `RexPrefs` automatically syncs preferences through `RexPrefsProvider` (`content://com.rexinsta.android.prefs/all`) without root.

---

## Features

### General & Declutter
- **Ad & Clutter Blocking:** Hide sponsored posts across Home Feed, Stories, Reels, and Explore, plus suggested-for-you units, Meta AI / Muse prompts, surveys, and upsell overlays.
- **Analytics & Telemetry Blocking:** Drop Falco, Loom, and `logging_client_events` tracking beacons.
- **Declutter Stats:** Daily counters of filtered items visible in the RexInsta app.
- **Keep My Place:** Prevents warm/hot-start feed refreshes from jumping back to the top of Home.
- **Clean Shared Links:** Unwraps `l.instagram.com` redirects and strips `igsh`, `igshid`, `fbclid`, and `utm_*` tracking parameters.
- **Copy Text Anywhere:** Long-press captions, comments, or profile bios (`IgTextView`) to copy straight to clipboard.
- **Accounts-First Search & Explore Stat Pills:** Prioritizes account matches in search and overlays compact stat pills on Explore tiles.
- **Notes Controls:** Hide the Notes tray & Friend Map, or apply custom note bubble colors.
- **Unlimited Accounts:** Bypasses Instagram's logged-in account cap.
- **In-App Quick Access:** Long-press the Explore/Search tab inside Instagram to open the RexInsta Quick Shortcuts panel.

### Feed & Content Filters
- **Unified Filter Engine (`FeedFilterEngine`):** Shared or per-surface rules for Feed, Reels, Stories, Explore, and Profiles.
- **Granular Predicates:** Filter by ads, suggested units, AI-labeled posts, paid partnerships, post age, video duration, minimum likes, whole-word hidden words, and hidden accounts.
- **Hide Like This:** One-tap temporary hiding of an account or word with instant undo.
- **Grid Feed Layout:** Converts the Home feed `RecyclerView` into a 2- or 3-column `GridLayoutManager`.
- **Story Tray Filters:** Hide already-watched stories or show Close Friends stories only.
- **Hide People from Search & Suggestions:** Keep chosen usernames out of search results and suggestions.
- **Confirm Pull-to-Refresh & Post Button Customization:** Confirmation gate on swipe-to-refresh; hide post share/repost buttons or like/comment counts.

### Media Quality, Reels & Player
- **Max Video Quality (DASH):** Forces the highest-bitrate DASH representation so adaptive bitrate cannot downgrade quality.
- **Max Photo Quality:** Prefers full-resolution `ExtendedImageUrl` candidates.
- **Play Region-Muted Audio:** Unmutes songs Instagram restricts by region (`AudioMutingInfo`) and hides the muted-audio toast.
- **Start Videos With Sound & Silent Camera Shutter:** Unmuted playback on start + silenced `MediaActionSound` shutter.
- **Disable Autoplay:** Stops feed videos from auto-playing.
- **Docked Reels Playback Panel:** Floating bar with speed cycle (`0.5x` / `1x` / `1.5x` / `2x`), `-10s` / `+10s` seek, brightness, volume, and Picture-in-Picture (PiP).
- **Custom Tap/Hold & Gestures:** Long-press 2x speed hold, swipe-left to open author profile, post-date badge, and sort profile reels by views.
- **Reels Auto-Scroll & Daily Budget Limit:** Auto-advance reels (skipping ads/photos), daily watch-time limit with break lock, and option to disable reel scrolling outside the Reels tab.

### Action Buttons, Downloads, Private Gallery & Media3 Editor
- **Overlay Action Buttons:** Solid, Blurred, or Invisible button styles with tap-to-download and long-press action menu.
- **HD & Bulk Downloads:** Download HD photos/videos, bulk carousels/stories, series episodes, audio tracks, and stickers with customizable filename templates (`{username}`, `{source}`, `{date}`).
- **Open in External Players:** Launch any video directly in VLC, MX Player, or system players via `ACTION_VIEW`.
- **Private Gallery & Smart Folders:** Local library (`PrivateGalleryStore`) with dynamic smart folders, download history, bulk **ZIP export**, and biometric/PIN **Locked Folders**.
- **Repost from Gallery:** One-tap repost of any saved photo/video straight to Instagram Stories, Feed, or Reels.
- **Built-in Photo & Video Editor:** Canvas/ColorMatrix photo adjustments (exposure, contrast, warmth, rotation, text overlay) and **AndroidX Media3 Transformer** video trimming.

### Stories & Messages UX
- **Ghost Mode & Seen Controls:** Master Ghost Mode toggle, manual story mark-seen, local-only DM seen, and hide typing indicator.
- **Story Archive & Viewer Ranking:** Local watched/liked story log plus viewer list search, liked-only filter, and top-viewer ranking.
- **Auto-Save Stories:** Automatically saves stories from watchlisted accounts without duplicates.
- **45s Story Music & Long Video Splitter:** Unlocks extended story music duration and splits long videos into consecutive story parts via Media3.
- **Custom Sticker Swatches & Gradient Text:** Saved color swatches and `LinearGradient` text styling.
- **Per-Chat Themes & Schedules:** Custom wallpapers, bubble/text colors, and automatic day/night chat schedules.
- **Chat Filters & Hidden Chats:** Filter inbox by Unread, Waiting on You, Groups, or Muted; hide chosen threads from inbox, search, and badges.
- **Giphy Link Paste & Pinned GIFs:** Resolve pasted Giphy URLs/IDs directly and pin favorite GIFs.
- **Voice Notes & DM Cleanup:** Convert audio/video to AAC `.m4a` voice notes via Media3, download voice notes, multi-unsend helper, and hide shared reels or call buttons.

### Look & Feel, Profiles, Security & Feature Lab
- **OLED & Gradient Themes:** Pitch-black OLED and multi-color gradient presets, shareable JSON presets, and automatic day/night switching.
- **Custom Fonts (Fontsource):** One-tap font downloads (Inter, Poppins, Montserrat, Space Grotesk, JetBrains Mono, Plus Jakarta Sans) applied across `IgTextView`.
- **Notification Pill & Confirm Undo Timer:** Floating notification pill with 500-event history; confirm likes/follows/reposts via alert dialog or 3-second countdown undo timer.
- **Bottom Navigation & Messages-Only Mode:** Hide Reels, Explore, or Create tabs, or enable Messages-Only mode.
- **Profiles & User Hub:** Follows-you-back badge, full exact counts, PFP/highlight zoom & Save HD dialog, local profile visit log, and per-person User Hub.
- **Biometric / PIN App Lock & Safe Mode:** Device credential lock on launch (`KeyguardManager`) and Safe Mode toggle to launch Instagram cleanly without hooks.
- **MobileConfig Feature Lab & IG Developer Options:** Live `MobileConfigOverridesTableHolder` overrides, searchable `params_map.txt` config browser, and Instagram's native internal Developer Options unlock.
- **Encrypted Backups:** Export/import all settings as plain JSON or password-protected **AES-256-GCM**.

---

## Building from Source
- **GitHub Actions:** Trigger the **Build RexInsta APK** workflow (`workflow_dispatch`) to compile and download `RexInsta-debug-apk`.
- **Android Studio:** Open this repository and run **Build → Build APK(s)** (requires JDK 17 & Android SDK 35).
