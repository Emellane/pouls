# Pouls — the pulse of your network

**Pouls** is a lightweight, battery-efficient Android app that displays **download speed** (receive) and **upload speed** (send) in real time:

- in a **persistent, silent notification**, pinned at the top of the notification shade,
  just below the clock and Quick Settings (with a small `↓↑` icon next to the time
  in the status bar);
- optionally, in a **floating pill** always visible at the top of the screen, over
  other apps, draggable with a finger (the clock stays above it).

The app screen uses a **single, clean dark theme**: a soft blue-slate background with
subtle pastel halos, a main card with large numbers and a real-time mini-graph,
segmented selectors, discreet notes. Version 1.7 adopts a **pastel** palette (mint, sky
blue, peach, lavender) and a **launcher icon made of a mosaic of small cubes**. Version
1.8 strengthens **ergonomics and accessibility**: real indicator status, cards announced
as a single switch by TalkBack, 48 dp segments with spoken descriptions, persistent
permission messages, “Mesure…” (“Measuring…”) before the first reading, an “Avancé”
(“Advanced”) section, and collapsible notes. **1.8.1** is an internal refactoring
(“wave 2”) with **no functional change**: notification factory and day/night colors moved
to resources, dedicated controllers (preview, indicator, graph, pill geometry,
permissions), and **69 tests** (Robolectric restricted to tests). **1.9.0** is a
**branding-only release**: the app, its notification and the showcase site become **Pouls**,
with the tagline “Le pouls de votre réseau” (“The pulse of your network”). Only display
strings, version metadata and assets changed, so 1.9.0 installs over 1.8.1. **1.9.1** is a
maintenance release with review corrections: the full SHA-256 is shown in the hero, language
switching uses canonical URLs, French labels are aligned, the floating-pill title comes from
`app_name` and the footer version from the installed package; branding tests and a
showcase/checksum checker bring the suite to **70 tests**. Package, permissions, manifest,
signing key and security model are unchanged, so 1.9.1 installs over 1.9.0.

- **Ready-to-install APK**: [`dist/Pouls-1.9.1.apk`](dist/Pouls-1.9.1.apk) (~75.0 KB) —
  checksums in [`dist/SHA256SUMS.txt`](dist/SHA256SUMS.txt)
- **Showcase site**: [emellane.github.io/pouls](https://emellane.github.io/pouls/) —
  design mockups, features, install steps and changelog, in English by default with a
  [French version](https://emellane.github.io/pouls/fr/)
- **Compatibility**: Android 8.0+ (API 26), targeting Android 16 (API 36)
- **Zero third-party runtime dependencies**: no AndroidX, no external library (Robolectric
  only for tests); Kotlin + Android API
- **No ads, no Internet access**: the `INTERNET` permission is not even requested
- **Security**: defensive audit followed by an **aggressive pentest**, fixes and reports in
  [`SECURITY_AUDIT.md`](SECURITY_AUDIT.md) — the detailed security audit and pentest report
  (backup disabled, internal broadcast protected by a signature permission, dedicated
  release signing key, non-exported boot receiver, speeds hidden on the lock screen,
  anti-tapjacking on Android 8–16, pill confined to usable areas, APK signature v2 + v3);
  automated ADB pentest tool [`tools/pentest-adb.ps1`](tools/pentest-adb.ps1)

## Design preview (mockups)

> **Design mockups, not device captures.** These images were rendered from the app's
> real palette, layout tokens, strings and launcher icon vectors. Speeds, dates,
> secondary notifications and the reading app behind the floating pill are illustrative.

[![Design preview board: three phone mockups — app screen, notification shade and floating pill — in the soft slate pastel theme](docs/screenshots/design-preview.png)](docs/index.html)

| App screen | Notification shade | Floating pill |
|---|---|---|
| <img src="docs/screenshots/app-main.png" width="230" alt="App screen mockup: Pouls header with active indicator badge, live download 12,4 Mo/s and upload 2,8 Mo/s with a mini-graph, notification and pill switches, frequency 1 s, unit Mo/s, restart on boot."> | <img src="docs/screenshots/notification-shade.png" width="230" alt="Notification shade mockup: silent Pouls card at the top of the shade showing 4,4 Ko/s down and 3,5 Ko/s up, with download, upload and Stop actions."> | <img src="docs/screenshots/floating-pill.png" width="230" alt="Floating pill mockup: translucent capsule with 1,2 Mo/s down and 23 Ko/s up floating over a reading app."> |

| | |
|---|---|
| **01 App screen** | Live preview with tabular figures and a smoothed mini-graph, one-tap notification and pill switches, frequency and unit selectors, plus an Advanced section. |
| **02 Notification shade** | The silent “Pouls” card sits as the first card at the top of the shade, with both speeds updated in place and a single Stop action. |
| **03 Floating pill** | An optional translucent capsule above other apps. Drag it anywhere between the status bar and navigation bars; its position is remembered. |

The launcher icon is a pixel mosaic of **225 pastel cubes** on a 15×15 grid (41 shades),
with sky-blue ↓ download and peach ↑ upload arrows and a monochrome layer for Android 13+
themed icons: [`docs/screenshots/launcher-icon.png`](docs/screenshots/launcher-icon.png).

### Showcase site

A self-contained static showcase site (no build step, no dependency, no external request)
is published with GitHub Pages at **<https://emellane.github.io/pouls/>** (French version:
**<https://emellane.github.io/pouls/fr/>**) and lives in [`docs/`](docs/):

- [`docs/index.html`](docs/index.html) — English showcase (default): design preview with
  lightbox, features, visual language, security, installation steps, changelog and
  download of the 1.9.1 APK;
- [`docs/fr/index.html`](docs/fr/index.html) — French version mirroring the English page
  section for section, with a language switch that keeps the current section;
- [`docs/download/`](docs/download/) — a copy of the release APK and its
  `SHA256SUMS.txt`, so the site works standalone;
- [`docs/screenshots/`](docs/screenshots/) — the design mockup images and icon;
- [`docs/assets/`](docs/assets/) — hand-written CSS and JavaScript plus the local Roboto
  variable font (Apache 2.0, license and notice alongside), with no external request.

Preview it locally by opening `docs/index.html` in a browser, or serve the folder:
`python -m http.server --directory docs 8000` (then open `http://localhost:8000/`).
GitHub Pages serves the `main` branch from the `/docs` folder.

Before publishing, validate section parity, local links/assets, language-switch URLs
and APK/checksum consistency with the standard-library checker:

```powershell
python tools\check_showcase.py
```

## Version history

| Version | Changes |
|---|---|
| **1.9.1** | **Maintenance release - review corrections**: full SHA-256 shown in both showcase heroes (clipboard fallback), canonical `fr/` and `../` language-switch links, aligned French "pastille flottante" glossary, floating-pill title from `R.string.app_name`, footer built from the installed `versionName` via `R.string.footer` (`Version %1$s`), `BrandingTest` + literal "Pouls" notification-title assertion, and `tools/check_showcase.py`. **70 tests** (52 JUnit + 18 Robolectric); package `fr.debitreseau.indicateur`, namespace, theme name, preferences file, notification channel IDs, permissions, manifest and signing key unchanged; installs over 1.9.0. |
| **1.9.0** | **Branding release — Pouls**: launcher label, notification title, floating-pill window title, in-app header/subtitle/footer and showcase site become **Pouls**, with the tagline “Le pouls de votre réseau” (“The pulse of your network”) and a new bilingual EN/FR site. Only display strings, version metadata and assets changed: package `fr.debitreseau.indicateur`, namespace, theme name, preferences file, notification channel IDs, permissions, hardened manifest, signing key/certificate (`CN=Debit Reseau`) and **69 tests** are unchanged — no functional change; installs over 1.8.1. |
| **1.8.1** | **Internal refactoring (wave 2)**: extraction of `NotificationFactory` (channel and notification; notification colors moved to `values/colors.xml` and `values-night/colors.xml`), `IndicatorController` + `BootStartPolicy` (start and restart), `OverlayEnableFlow` (permission state machine, fixes the double start after notification permission is granted), `OverlayGeometry`/`OverlayDragState` (pill position and drag), `GraphBuffer` (mini-graph ring buffer), `PreviewController` (preview sampling), `bindCheckableCard`; renamed `indicatorRequested` while keeping the legacy SharedPreferences key `"enabled"`; **69 tests** (0 failures), Robolectric as a test dependency only; **no functional, permission, manifest, or signature change**. |
| **1.8** | **Ergonomics and accessibility**: header badge driven by the real state (“INDICATEUR ACTIF” (“INDICATOR ON”) with a pulsing mint dot / “INDICATEUR ARRÊTÉ” (“INDICATOR OFF”) with a static dot), **“Notification de débit” (“Speed notification”) card placed first** and renamed, clickable cards announced as a **single switch** by TalkBack (`CheckableCardLayout`, checked state/`stateDescription` synchronized, visual switches hidden from accessibility), **48 dp** segments with full spoken descriptions (“Fréquence : toutes les 2 secondes, équilibré” — “Frequency: every 2 seconds, balanced”) and announced selected state, **persistent messages** when a permission is missing or notifications are turned off (Toasts kept), **“Mesure…” (“Measuring…”)** before the first reading (~350 ms), 12 sp micro-labels, `dimens.xml` **tokens** (spacing, radii, touch targets) and wider margins in `values-sw600dp`, a distinct **“Avancé” (“Advanced”)** section for “Relancer au démarrage” (“Restart on boot”), **collapsible notes** under “Pourquoi seulement une icône ?” (“Why only an icon?”), element heights that adapt to large system fonts. No new permission, no manifest change; 12 `filterTouchesWhenObscured` attributes (the 11 existing ones + the new card). |
| **1.7** | **Pastel “soft slate” redesign and mosaic icon**: new soft dark palette (blue-slate background, pastel halos, cream/lavender text, **mint** accent for the real-time dot, **sky blue** for download, **peach** for upload, **lavender** for selection), notification variants recalibrated for night/day; **pixelated launcher icon** made of a mosaic of 225 small pastel cubes on a 15×15 grid (41 shades, slate joints) with sky-blue ↓ and peach ↑ arrows in 22 beveled cubes and a dedicated monochrome layer for Android 13+; **opening effects** (cold launch only, skipped if system animations are disabled): shade fade + slight zoom (~220 ms), staggered reveal of the 9 sections (~320 ms, 45 ms offset), mini-graph drawn from left to right (~650 ms, no allocation) and gentle pulse of the mint dot (stopped on pause). |
| **1.6** | **Visual improvements and optimization**: smoothed mini-graph (cubic curves, reference lines, glowing head points, scale that eases back down), colored arrow tiles in the preview, *ripple* touch feedback on cards and segments, tabular figures (`tnum`) on the screen, the pill and the notification, “RÉGLAGES” (“SETTINGS”) section title, gradient pill and thin vertical separator; performance side: `PendingIntent` and notification action cached, drag bounds computed once instead of on every move, text written only when it changes, color change removed from the layout. |
| **1.5** | **Aggressive pentest** (section 8 of the report): hardened anti-tapjacking on Android 8–11 (`filterTouchesWhenObscured` on the root and the 10 interactive controls), floating pill confined between the status bar/notch and the navigation bar, **v2 + v3** APK signing, automated ADB pentest tool `tools/pentest-adb.ps1`. |
| **1.4** | **Residual risks addressed**: speeds hidden on the lock screen (`v3` channel + `VISIBILITY_PRIVATE`), anti-tapjacking protection for the app screen (`setHideOverlayWindows` + normal `HIDE_OVERLAY_WINDOWS` permission), **Android 16** target (`compileSdk`/`targetSdk` 36), distribution checksums `dist/SHA256SUMS.txt`, encrypted backup of the signing key. |
| **1.3** | **Security hardening** (see `SECURITY_AUDIT.md`): Android backup disabled (`allowBackup=false` + extraction rules), internal state broadcast protected by a signature permission `INTERNAL_STATE`, `BootReceiver` not exported, **release APK signed with a dedicated RSA 4096 key** (no more debug key). ⚠️ Signature change: uninstall the previous version before installing 1.3. |
| **1.2** | **Single, clean dark theme**: midnight-blue gradient background, main card with speed mini-graph, segmented selectors (1 s / 2 s / 5 s, MB/s / Mb/s), shortened labels, discreet notes. Optional **floating pill** (dedicated switch, “Display over other apps” permission, draggable, position remembered). |
| **1.1** | Notification moved up into the main shade list (normal-importance channel, still silent): in 1.0, low importance put it in “Silent notifications”, at the very bottom of the shade on Samsung One UI. |
| **1.0** | Initial version: real-time indicator, preview, frequency / unit settings, restart on boot. |

## Overview

```text
Status bar        22:58  ↓↑  …                         ← small icon next to the time

Expanded shade    ┌──────────────────────────────────────────┐
(One UI 7)        │  (icon)   ↓ 4,4 Ko/s    ↑ 3,5 Ko/s   ⌄  │  ← first card, below the clock
                  └──────────────────────────────────────────┘

Floating pill     ┌──────────────────────────┐
(optional)        │  ↓ 1,2 Mo/s   ↑ 23 Ko/s  │  ← top right, over other apps,
                  └──────────────────────────┘     draggable with a finger
```

The app UI is in French (`Ko/s` = KB/s, `Mo/s` = MB/s). When expanded (chevron), the notification shows both speeds in larger type, the refresh frequency (“Actualisé toutes les 1 s” — “Refreshed every 1 s”) and a **Stop** (“Arrêter”) button. Tapping the notification or the pill opens the app screen.

## Why a notification, an icon and a pill?

The clock area belongs to the system (SystemUI): **no third-party app can draw text next to the time** on Android 15. Only a small notification icon (`↓↑` for this app) can appear there, to the right of the time. The numbers are therefore shown:

1. in a foreground-service **notification**, silent and non-intrusive: pull down
   the shade, it is at the very top of the list;
2. optionally, in a **floating pill** (`TYPE_APPLICATION_OVERLAY`) placed just
   below the status bar: it stays visible over all apps and can be dragged with a
   finger (a simple tap opens the app). It cannot cover the status bar itself, which
   is reserved for the system.

If your phone already offers a built-in speed indicator in its settings
(Display / Status bar), that is a manufacturer feature, independent of this app.

## Installation

> ⚠️ **Updating from 1.0, 1.1 or 1.2**: those versions were signed with the debug key;
> versions 1.3 to 1.9.1 use a dedicated release key. Android refuses an update between two
> different signatures: **uninstall the old version first** (the settings, which are not
> sensitive, will be reset), then install 1.9.1. Subsequent installs
> (1.3/1.4/1.5/1.6/1.7/1.8/1.8.1 → 1.9.0 → 1.9.1, then later versions) will work normally,
> without uninstalling, as long as the same key is used.

1. Copy `dist/Pouls-1.9.1.apk` to the phone, then open it to install it
   (allow installs from this source if prompted).
   Or, with the phone connected over USB / paired wireless debugging:

   ```powershell
   adb uninstall fr.debitreseau.indicateur   # only if a 1.0–1.2 version is installed
   adb install dist\Pouls-1.9.1.apk
   ```

   Optional integrity check before installing:
   `Get-FileHash dist\Pouls-1.9.1.apk -Algorithm SHA256` must return
   `8826DBE79B095B087DFC2449A3E894C262A5B9EB22BA99763D4AFF15A97D0684` (see `dist/SHA256SUMS.txt`).

2. Open **Pouls**, enable the **“Notification de débit”** card,
   then accept the notification permission request (Android 13 and later).
3. Pull the notification shade down: the **Pouls** card is at the top,
   with both speeds updated in real time.
4. For the floating pill: enable **“Pastille flottante”**, then allow
   **“Afficher par-dessus les autres applications”** (“Display over other apps”)
   in the system screen that opens.
   If the indicator was not active yet, it is enabled automatically.

> The release APK is signed with a **dedicated RSA 4096 key** (`CN=Debit Reseau`,
> SHA-256 certificate fingerprint `cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91`),
> stored in `keystore/release.jks` (outside the repository). The key and certificate subject
> keep their historical `Debit Reseau` name; only the display name became Pouls. See the
> “Release signing” section.

## App screen (pastel “soft slate” dark theme)

The screen is **always in dark theme** (the app does not follow the system light
theme): soft blue-slate background (`#2A334A`) with a vertical halo and a subtle
lavender glow at the top right, cards with rounded corners (26 dp), a slate gradient
and a thin border, `sans-serif-medium` typography, light system bar icons,
edge-to-edge mode handled with `WindowInsets`.

| Element | Role |
|---|---|
| **Header** | **“INDICATEUR ACTIF”** (“INDICATOR ON”) badge with a mint dot that pulses gently when the indicator is running, or **“INDICATEUR ARRÊTÉ”** (“INDICATOR OFF”) with a dimmed static dot otherwise (driven by the real state, readable even with system animations off). Title “Pouls”, subtitle “Le pouls de votre réseau” (“The pulse of your network”). |
| **Notification de débit** (Speed notification) | **Primary action, placed before the preview.** Enables / disables the service, the notification and (as a consequence) the pill. Subtitle “Icône ↓↑ près de l'heure et débits en tête du volet” (“↓↑ icon next to the clock and speeds at the top of the shade”); if notification permission is missing or notifications are turned off, it becomes a persistent message (see below). The whole card is clickable with *ripple*; TalkBack announces it as a single switch, with synchronized checked state. |
| **“Aperçu en direct” (Live preview) card** | Unit badge (`Mo/s` or `Mb/s`), pastel arrow tiles ↓ **Descendant** (Download, sky blue) and ↑ **Montant** (Upload, peach), large tabular figures (`tnum`, stable width), and a **mini-graph** of the last 40 samples: **smoothed** sky-blue and peach curves with gradient fill, discreet reference lines (25 / 50 / 75 %), baseline and a **glowing dot** on the most recent value. The scale rises immediately on a spike and then gradually eases back down (8 % per sample). Fed only while the app screen is visible; displays **“Mesure…”** (“Measuring…”) during the ~350 ms before the first reading. |
| **Pastille flottante** (Floating pill) | Enables the pill at the top of the screen. Requests the “Display over other apps” permission, then notifications if needed, and enables the indicator if it was not already on. Clickable card with *ripple*, a single switch for TalkBack. |
| **Fréquence** (Frequency) | Segmented selector: **1 s** (Temps réel / Real-time, default), **2 s** (Équilibré / Balanced) or **5 s** (Économe / Saver), with a caption on the right. Segments **48 dp** minimum, expandable with large fonts; each carries a full spoken description (“Fréquence : toutes les 2 secondes, équilibré” — “Frequency: every 2 seconds, balanced”) and an announced selected state. Applied immediately, without restarting. |
| **Unité** (Unit) | Segmented selector: **Mo/s** (bytes per second, base 1024) or **Mb/s** (bits per second, base 1000), with captions “Octets par seconde” / “Bits par seconde” (“Bytes per second” / “Bits per second”) and spoken descriptions “Unité : mégaoctets par seconde” / “mégabits par seconde” (“Unit: megabytes per second” / “megabits per second”). |
| **Avancé → Relancer au démarrage** (Advanced → Restart on boot) | Separate block from everyday settings: resumes the indicator after a phone reboot if it was active (enabled by default). Accessible switch card. |
| **Notes repliables** (Collapsible notes) | Collapsed by default under **“Pourquoi seulement une icône ?”** (“Why only an icon?”): reminder that Android only allows a `↓↑` icon next to the time, that the numbers are at the top of the shade or in the pill, and that no measurement takes place with the screen off (no wakelock, no Internet connection). |

The settings card opens with a discreet section title **“RÉGLAGES”** (“SETTINGS”) (spaced
uppercase, **12 sp** since 1.8, like the other micro-labels). The segmented selectors are
`TextView`s with a *selector* background (`state_selected`), a rounded *ripple* and a
*selector* text color: bordered lavender background and light text for the active
segment, secondary text for the others. More compact and more readable than the old
radio buttons.

The 1.7 palette also tunes the **notification**: night variants (`#F7F4FF` for values,
`#9BDEF6` download, `#FFB9A2` upload) and day variants (deep slate-blue text, darkened
accents) to keep sufficient contrast on both the light and the dark shade.

### Ergonomics and accessibility (1.8)

- **Clearer hierarchy**: the “Notification de débit” activation card precedes the
  preview; the header badge reflects the real state (on/off) instead of a permanent
  “TEMPS RÉEL” (“REAL TIME”); the mint dot pulses only when the indicator is running and
  stays static (alpha 0.35) otherwise.
- **One accessible node per switch**: `CheckableCardLayout` exposes the card as a
  *switch* (role, `isCheckable`, checked state, `stateDescription` “Activé”/“Désactivé”
  (“On”/“Off”) on Android 11+), with a full `contentDescription`; visual `Switch` widgets
  are marked `importantForAccessibility="no"`. Clicking anywhere on the card remains
  active, with the same anti-tapjacking filters.
- **Accessible segments**: minimum height **48 dp**, no `singleLine` (text can wrap onto
  two lines at 150–200 %), explicit `contentDescription` per segment and announced
  selected state (`stateDescription` “Sélectionné”/“Non sélectionné” (“Selected”/“Not
  selected”) on Android 11+, `isSelected` otherwise). Decorative arrow tiles also follow
  the text size (`wrap_content` + minimum 22 dp).
- **Persistent errors**: the main card subtitle durably displays “Autorisation requise —
  toucher pour activer les notifications” (“Permission required — tap to enable
  notifications”) or “Notifications désactivées — toucher pour ouvrir les réglages”
  (“Notifications disabled — tap to open settings”) (peach tint, 5.75:1 contrast on the
  card); Toasts are kept as confirmation. Before the first reading (~350 ms), the preview
  displays **“Mesure…”** (“Measuring…”) instead of “0 o/s”.
- **Tokens and large screens**: `values/dimens.xml` centralizes spacing
  (4/8/12/16/20/28 dp), radii (26/16/12/50/100 dp), touch targets (48 dp) and
  micro-labels (12 sp); `values-sw600dp/dimens.xml` sets content side margins to
  **80 dp** on tablets and foldables. The “Avancé” (“Advanced”) section groups restart on
  boot, and the notes are collapsible.
- **No security change**: same 7 permissions, same hardened manifest, same v2+v3 signing
  key; 12 `filterTouchesWhenObscured="true"` attributes (the 11 original ones plus the
  new “Relancer au démarrage” card).

### Opening effects (1.7, adjusted in 1.8)

- On **cold launch only** (`savedInstanceState == null`): shade fade + slight zoom
  (alpha 0 → 1, scale 0.985 → 1, ~220 ms), then **staggered reveal of the sections**
  (11 children of `#content` since 1.8; alpha 0 → 1, translationY 14 dp → 0, ~320 ms,
  40 ms offset + 45 ms per section).
- The **mini-graph is drawn from left to right** (~650 ms) by clipping with `clipRect`
  in `onDraw()`, with no allocation; restarted when the preview starts, cancelled when
  the view is detached.
- The **mint dot** pulses gently (alpha 1 → 0.35, scale 1 → 0.8, ~900 ms, back and forth,
  infinite repeat) **only if the indicator is active** and the screen is visible
  (`onResume()`); it stops immediately in `onPause()` and as soon as the indicator is
  stopped, returning to the static state (alpha 0.35).
- **With system animations disabled** (`ValueAnimator.areAnimatorsEnabled() == false`):
  all effects are skipped and the screen appears directly in its final state. No waiting
  screen, no wakelock, no additional permission.

### Launcher icon (1.7)

An adaptive 108 dp icon made of a **pixelated mosaic of 225 small pastel cubes**
(15×15 grid, 41 shades) on slate joints, lighter at the top left. The foreground overlays
22 **beveled cubes** (bright top edge, shaded bottom edge) forming a **sky-blue ↓ arrow**
(column 5, rows 4–8) and a **peach ↑ arrow** (column 9, rows 6–10), within the 72 dp
circular safe zone (maximum radius 33.21 dp). A **dedicated monochrome layer**
(`ic_launcher_monochrome.xml`, silhouette of the 22 cubes) is provided to Android 13+
themed icons via `mipmap-anydpi-v33`.

## Floating pill (Pastille flottante)

- **Window**: `TYPE_APPLICATION_OVERLAY`, `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL |
  FLAG_LAYOUT_IN_SCREEN`, dark translucent capsule with a vertical gradient (bluish
  border, thin vertical separator between download and upload), tabular figures (`tnum`),
  readable over any app.
- **Default position**: top right, 8 dp from the edge and 4 dp below the status bar
  (actual bar heights + cutout area via `WindowInsets`). The position is **remembered**
  (`overlayX`, `overlayY` in preferences) and brought back on screen after a rotation or
  a size change.
- **Interaction**: drag to move; simple tap to open the app. Screen and system-bar bounds
  are computed **once at the start of the gesture** (not on every move); the move uses
  bounded floating-point arithmetic, insensitive to large movements.
- **Hidden on the app screen**: `MainActivity` enables `window.setHideOverlayWindows(true)`
  (Android 12+) with the normal `HIDE_OVERLAY_WINDOWS` permission; while the Pouls
  screen is displayed, all non-system floating windows — including the pill — are hidden
  above it (anti-tapjacking). The pill reappears as soon as you leave the app.
- **Confined to usable areas**: `overlayVerticalBounds()` bounds the vertical position
  between the bottom of the status bar / notch (+ 4 dp) and the top of the navigation bar
  (− pill height − 4 dp). These bounds apply to default placement, drag-and-drop, the
  remembered position and repositioning after rotation: the pill can never cover or get
  lost under the system bars.
- **Lifecycle**: created and updated by `SpeedService` (same values, same cadence as the
  notification); removed when the indicator stops, when the permission is revoked, or if
  the system refuses the window (no crash).
- **Permissions**: “Afficher par-dessus les autres applications” (“Display over other
  apps”, `SYSTEM_ALERT_WINDOW`, system settings screen) and notifications (the foreground
  service is still required). The app screen handles the return from settings
  (`onResume`) and automatically continues to the notification request if it has not been
  granted yet.

## Battery efficiency: what is done (and what is not)

| Choice | Effect |
|---|---|
| **No measurement with the screen off** | A dynamic `ACTION_SCREEN_OFF` / `ACTION_SCREEN_ON` receiver stops the scheduled task and resets the calculation. On wake, a new baseline is taken: no false spike due to sleep. With the screen off, the app does **nothing** (no notification, no pill, no calculation). |
| **No wakelock, no alarms** | The cadence is driven by a simple `Handler` on the main thread, with no `AlarmManager`, no `WakeLock`, no `JobScheduler`. The CPU can sleep freely. |
| **Reads two kernel counters** | `TrafficStats.getTotalRxBytes()` and `getTotalTxBytes()` are cumulative counters provided by the system: no packet capture, no local VPN, no socket. Cost per measurement: a few microseconds. |
| **No network permission** | The app does not have the `INTERNET` permission: it is structurally unable to send or receive data. |
| **Notification republished only when needed** | The formatted text (and the frequency / theme) serves as a key: `NotificationManager.notify()` is called only when the displayed text actually changes. The `PendingIntent`s (content, stop, re-display) and the “Arrêter” (“Stop”) action are **cached** once per service: no more binder calls to the system to rebuild them on each update. |
| **Text written only if it changes** | The preview, the pill and the captions compare the current text before calling `setText()`: a stable speed (0 B/s at rest, for example) causes no re-layout. |
| **Pill at no extra cost** | It reuses the same two `TextView`s updated on each measurement; no sensor, no wake-up, no additional rendering when the screen is off. |
| **Preview and mini-graph limited to the foreground** | Sampling and graph drawing start in `onResume()` and stop in `onPause()`. The graph only has 40 points and 2 curves, redrawn at the chosen frequency, with no allocation in `onDraw()` (paths, paints and gradients reused); the 1.7 reveal only adds a `canvas.save()` / `clipRect()` / `restoreToCount()`. |
| **Opening effects with no lasting cost** | Fade, zoom and staggered reveal only last ~0.6 s at cold launch and are cancelled/reset as soon as `onPause()`; the mint dot pulse stops in `onPause()`; animations are skipped if the system disables them. No wakelock, no extra measurement loop, no permission. |
| **APK of ~75.0 KB, no AndroidX** | No engine, no database, no periodic background wake-up. |

The **Saver (5 s)** mode divides by five the number of measurements, notification updates
and pill updates compared to Real-time mode (1 s).

## Internal workings

```text
pouls/
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── gradlew, gradlew.bat, gradle/wrapper/
├── dist/Pouls-1.9.1.apk             ready-to-install release APK (signed v2 + v3, dedicated key)
├── dist/SHA256SUMS.txt               SHA-256 checksums of the APK and the signing certificate
├── SECURITY_AUDIT.md                 audit and aggressive pentest reports (2 campaigns, severities)
├── tools/pentest-adb.ps1             automated ADB pentest (T01–T09) + tools/pentest-results.txt
├── tools/check_showcase.py           bilingual showcase and APK/checksum consistency checker
├── keystore/release.jks              dedicated release signing key (outside the repo, back it up)
├── keystore.properties               signing secrets (outside the repo, back them up)
└── app/
    ├── build.gradle.kts              AGP 8.7.3, Kotlin 2.0.21, minSdk 26, targetSdk 36
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/fr/debitreseau/indicateur/
        │   │   ├── MainActivity.kt       pastel screen, preview, settings, real status, collapsible notes
        │   │   ├── CheckableCardLayout.kt accessible switch card (TalkBack, switch role)
        │   │   ├── SpeedService.kt       foreground service, notification, pill
        │   │   ├── NotificationFactory.kt channel and notification (day/night colors in resources)
        │   │   ├── IndicatorController.kt start/stop facade for the service + BootStartPolicy
        │   │   ├── OverlayEnableFlow.kt  permission request state machine
        │   │   ├── PreviewController.kt  preview sampling and texts
        │   │   ├── SpeedGraphView.kt     sparkline mini-graph + trace reveal
        │   │   ├── OverlayGeometry.kt    pill geometry + drag state (pure Kotlin)
        │   │   ├── GraphBuffer.kt        circular buffer and graph scale (pure Kotlin)
        │   │   ├── SpeedCalculator.kt    speed calculation + smoothing (pure Kotlin)
        │   │   ├── SpeedFormatter.kt     French formatting: Ko/s, Mo/s, Mb/s… (pure Kotlin)
        │   │   ├── AppPrefs.kt           SharedPreferences settings (+ pill position)
        │   │   └── BootReceiver.kt       restart on boot / after update
        │   └── res/
        │       ├── layout/activity_main.xml
        │       ├── layout/overlay_speed.xml            floating pill
        │       ├── layout/notification_speed.xml       compact notification
        │       ├── layout/notification_speed_big.xml   expanded notification
        │       ├── color/segment_text.xml              segment text color (selection)
        │       ├── xml/data_extraction_rules.xml       backup exclusions (Android 12+)
        │       ├── drawable/             bg_screen, bg_card, bg_pill, bg_segment*, ripple_*,
        │       │                         bg_arrow_tile_down/up, bg_overlay, bg_icon_tile,
        │       │                         bg_dot, ic_launcher_background/foreground/monochrome, ic_*
        │       ├── mipmap-anydpi*/       adaptive icon (dedicated monochrome on Android 13+)
        │       ├── values/               slate pastel palette, notification colors (day), texts,
        │       │                         theme, styles, dimens.xml (spacing, radii, targets, 12 sp)
        │       ├── values-night/         colors.xml (notification colors in dark theme)
        │       └── values-sw600dp/       dimens.xml (content side margins 80 dp)
        └── test/java/fr/debitreseau/indicateur/
            ├── SpeedCalculatorTest.kt      12 JUnit tests
            ├── SpeedFormatterTest.kt       9 JUnit tests
            ├── AppPrefsTest.kt             3 JUnit tests
            ├── SecurityHygieneTest.kt      3 JUnit tests
            ├── OverlayGeometryTest.kt      5 JUnit tests
            ├── OverlayDragStateTest.kt     5 JUnit tests
            ├── GraphBufferTest.kt          7 JUnit tests
            ├── OverlayEnableFlowTest.kt    5 JUnit tests
            ├── BootStartPolicyTest.kt      3 JUnit tests
            ├── AppPrefsRobolectricTest.kt  4 Robolectric tests
            ├── BootReceiverTest.kt         5 Robolectric tests
            ├── CheckableCardLayoutTest.kt  4 Robolectric tests
            ├── NotificationFactoryTest.kt  4 Robolectric tests
            └── BrandingTest.kt             1 Robolectric test
```

**70 unit tests** in total: 52 pure JUnit and 18 Robolectric (real Android context
simulated: SharedPreferences, notification channel, boot receiver, accessibility, branding).
Robolectric is used only on the test side (`testImplementation`), with
`android.useAndroidX=true` required by its classpath: **none of these libraries enters
the APK**.

### Speed calculation (`SpeedCalculator`)

- On each measurement: `instant speed = (counter − previous counter) × 1000 / Δt(ms)`,
  with `SystemClock.elapsedRealtime()` (monotonic clock, immune to time changes).
- The **first interval** is displayed as is; subsequent ones are smoothed by an
  exponential moving average (`0.5 × instant + 0.5 × previous`) to keep the numbers from
  flickering.
- A counter that goes backwards (reset) is treated as a zero delta; an unsupported
  counter (`-1`) counts as zero; a gap of more than 10 s restarts from the instant value.
- `reset()` clears the baseline: on start, screen wake and setting change, no false spike
  is produced. The first real number arrives ~350 ms after start or wake.

### Formatting (`SpeedFormatter`)

- Bytes mode: `o/s`, `Ko/s`, `Mo/s`, `Go/s`, `To/s`, base **1024**.
- Bits mode: `bit/s`, `kb/s`, `Mb/s`, `Gb/s`, `Tb/s`, base **1000**.
- Below the base unit: integer (`512 o/s`); above: one decimal below 100
  (`12,4 Mo/s`), none beyond (`150 Mo/s`), French comma, non-breaking space.
- Rounding never overflows into a higher unit (`1023,7 Ko/s` becomes `1,0 Mo/s`).

### Mini-graph (`SpeedGraphView`)

- Custom view with no allocation in `onDraw`: 40 samples in a ring (`FloatArray`),
  linear gradients created in `onSizeChanged`.
- Right-aligned sliding window (the latest sample is at the far right); with fewer than
  2 points, only the baseline is drawn. Scale = maximum of both series × 1.12; a zero
  series stays on the baseline.
- `clear()` resets the history; a zero starting point is added so the curve rises from
  the bottom of the card.
- 1.7 reveal: `playReveal()` animates a horizontal clipping of the trace from 0 to 1
  (~650 ms) (`clipRect` with a 10 dp margin on the right for the glow), restarted on each
  `startPreview()`, cancelled in `onDetachedFromWindow()`, skipped if system animations
  are disabled. Clipping allocates nothing in `onDraw()`.

### Service, notification and pill (`SpeedService`)

- Foreground service of type `specialUse` (declared in the manifest with its
  description); on Android 14+, `startForeground(..., FOREGROUND_SERVICE_TYPE_SPECIAL_USE)`.
- Notification channel `debit_reseau_indicateur_v3` with **`IMPORTANCE_DEFAULT`**: the
  notification belongs to the main shade list and sits at the top (on One UI, the old
  `IMPORTANCE_LOW` channel put it in “Silent notifications”, collapsed at the very bottom
  of the shade). The channel remains **silent**: null sound, no vibration, no light, no
  badge. Since heads-up pop-ups require `HIGH` importance, no banner appears on screen.
  Its visibility is **`VISIBILITY_PRIVATE`**: on the lock screen, the speeds are hidden by
  the system until unlocked.
- When the service starts, the old channels (`debit_reseau_indicateur` v1 with low
  importance, `debit_reseau_indicateur_v2` with public visibility) are deleted via
  `deleteNotificationChannel`, then the `v3` channel is created.
- **Ongoing** notification, `setOnlyAlertOnce`, no time, `STATUS` category, **private**
  visibility (content hidden on the lock screen). Custom compact and expanded views via
  `DecoratedCustomViewStyle`.
- Notification colors match the **system** light/dark theme (`onConfigurationChanged`
  updates the notification if the theme changes at runtime): the shade color follows
  SystemUI, independently of the app's own dark theme.
- **Floating pill**: see the dedicated section; `syncOverlayWithPrefs()` is called on
  start, on every setting change (`ACTION_REFRESH`) and after rotation.
- **Accidental swipe**: if the notification is swiped away by the user
  (`setDeleteIntent`), the service immediately shows it again.
- **Stop (“Arrêter”) button** in the expanded notification: cleanly stops the service,
  removes the pill and notifies the app screen (internal broadcast
  `ACTION_STATE_CHANGED`, limited to our package and protected by the signature
  permission `fr.debitreseau.indicateur.permission.INTERNAL_STATE`) so the switches
  update, even if the app stayed visible behind the shade.
- `START_STICKY`: if the system kills the service, it is recreated and `startForeground`
  is called again immediately. A “sticky” restart without an intent only restarts the
  service if the user had left it active.
- Idempotent start/stop: a double `ACTION_START` does not create a second service;
  `ACTION_STOP` works even if the service is not running.

### Screen (`MainActivity`)

- Native `android.app.Activity` (no AppCompat), dark
  `android:Theme.Material.NoActionBar` theme, edge-to-edge handled with `WindowInsets`
  on all versions (API 26 → 36), light system icons.
- **Anti-tapjacking**: `window.setHideOverlayWindows(true)` on Android 12+ (API 31+),
  with the normal `HIDE_OVERLAY_WINDOWS` permission; third-party overlays (and the pill)
  cannot cover the app's switches. In addition, for Android 8–11 (API 26–30) where this
  API does not exist, `android:filterTouchesWhenObscured="true"` is set on the screen
  root and on the **12 interactive controls** (switch cards, switches, segments,
  including the “Relancer au démarrage” card added in 1.8): any touch received while the
  window is obscured by an overlay is ignored by the framework.
- **Indicator**: requests `POST_NOTIFICATIONS` on first display (Android 13+). If
  denied, the switch returns to “off” and the app's notification settings screen opens if
  it can no longer be requested. If notifications are turned off in system settings, the
  app refuses to enable the indicator and opens that setting directly.
- **Floating pill**: if `Settings.canDrawOverlays()` is false, opens
  `ACTION_MANAGE_OVERLAY_PERMISSION` for the app and waits for the return in `onResume`;
  if granted, continues to notifications if needed, then enables the indicator and the
  pill (`overlayEnabled = true` + `ACTION_REFRESH`). A denial resets the switch to “off”
  with a message.
- `onResume()` ensures the service is running if the indicator was active (e.g. after a
  forced stop by the manufacturer) and resets a pill that was requested but has become
  impossible (permission revoked, indicator stopped).
- `onResume()`/`onPause()` register/unregister the internal `ACTION_STATE_CHANGED`
  receiver (with `RECEIVER_NOT_EXPORTED` on Android 13+; on Android 8–12L, with the
  `INTERNAL_STATE` signature permission), which resynchronizes the switches and the
  accessible state of the switch cards when the indicator is stopped from the
  notification.
- The local preview reads the same `TrafficStats` counters, feeds the large numbers and
  the mini-graph; it stops as soon as the screen is no longer visible.
- **Opening effects (1.7)**: prepared before the first draw only on cold launch and if
  `ValueAnimator.areAnimatorsEnabled()` is true; shade fade + zoom (`#root`) and
  staggered reveal of the **11 children of `#content`** (since 1.8), cancelled and reset
  to the final state in `onPause()`. The mint dot pulse (`live_dot`) runs in `onResume()`
  only if the indicator is active, and is cancelled/reset to the static state in
  `onPause()` or when the indicator stops.

### Restart (`BootReceiver`)

- **Non-exported** receiver (`android:exported="false"`): only protected system
  broadcasts can reach it; no third-party app can target it.
- `BOOT_COMPLETED`: restarts the indicator (and therefore the pill if it was enabled) if
  `enabled` **and** `autostart` are true and notifications are allowed.
- `MY_PACKAGE_REPLACED`: restarts the indicator after an app update if it was active (so
  it is not left off).
- Start failures (some manufacturers block foreground services at boot) are silently
  ignored: the indicator will resume the next time the app is opened.

## Requested permissions

| Permission | Why | Type |
|---|---|---|
| `FOREGROUND_SERVICE` | Run the service that carries the indicator | Normal |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Foreground service type (Android 14+) | Normal |
| `POST_NOTIFICATIONS` | Display the indicator notification | Requested from the user (Android 13+) |
| `RECEIVE_BOOT_COMPLETED` | Optional restart on boot | Normal |
| `SYSTEM_ALERT_WINDOW` | Optional floating pill over other apps | Special: granted by the user in “Display over other apps” |
| `HIDE_OVERLAY_WINDOWS` | Hide third-party floating windows above the app screen (`setHideOverlayWindows`, Android 12+) | Normal, granted automatically |
| `fr.debitreseau.indicateur.permission.INTERNAL_STATE` | Protect the internal state broadcast (service → screen) | **Signature** permission defined by the app, granted automatically to itself, unusable by third parties |

No network, location, storage or accessibility permission. Android backup is disabled
(`allowBackup="false"`, `fullBackupContent="false"`, exhaustive `dataExtractionRules`
rules): no data is exported by cloud backup, device transfer or `adb backup`.

## Building it yourself

Prerequisites: JDK 17 or later (tested with JDK 21), Android SDK with platform
**android-36** and **build-tools 36.0.0** installed (`ANDROID_HOME` or
`local.properties`). Gradle wrapper 8.10.2 is included.

```powershell
.\gradlew.bat assembleRelease        # minified release APK (R8): app/build/outputs/apk/release/app-release.apk
.\gradlew.bat assembleDebug          # debug variant: app/build/outputs/apk/debug/app-debug.apk
.\gradlew.bat testDebugUnitTest      # 70 unit tests (JUnit + Robolectric)
.\gradlew.bat lintDebug              # lint analysis
```

To reinstall the freshly built release APK:

```powershell
adb install -r app\build\outputs\apk\release\app-release.apk
```

Notes:

- `gradle.properties` contains `android.overridePathCheck=true` because the parent folder
  of this project is named “Projet par défaut” (non-ASCII character); without that
  line, AGP refuses to build on Windows.
- **Test-only dependencies**: `testImplementation("org.robolectric:robolectric:4.15.1")`
  and `android.useAndroidX=true` (required by Robolectric's AndroidX Test classpath)
  only concern `testDebugUnitTest`. No Robolectric, AndroidX Test or JUnit class enters
  the release APK (verified in `classes.dex` and the archive); the APK remains
  AndroidX-free. The first test run may require network access to download Robolectric
  metadata (afterwards the Gradle cache is enough with `--offline`).
- **Unit tests and accented paths**: on Windows, the Gradle test worker cannot load
  classes from a path containing a non-ASCII character (`ClassNotFoundException`).
  Compilation and the APK are unaffected. To run the tests from this folder, go through
  an ASCII path (junction) and stop any Gradle daemon started from the accented path:

  ```powershell
  cmd /c mklink /J C:\dev\pouls "C:\Users\<user>\Documents\Projet par défaut\debit-reseau"
  cd C:\dev\pouls
  .\gradlew.bat --stop
  .\gradlew.bat testDebugUnitTest
  ```

### Release signing

The release APK is **no longer signed with the debug key** (see `SECURITY_AUDIT.md`, SEC-03).
Signing uses a dedicated keystore:

- `keystore/release.jks`: PKCS#12, alias `debit-reseau`, RSA 4096 bits, validity 10,000 days,
  subject `CN=Debit Reseau, OU=Sideload, O=Debit Reseau, L=Personnel, C=FR` (historical
  identifiers, kept unchanged by the Pouls branding);
- `keystore.properties` (project root): `storeFile`, `storePassword`, `keyAlias`,
  `keyPassword`. The password is random (32 characters) and is not stored anywhere else.

`app/build.gradle.kts` reads `keystore.properties` and fails with an explicit message if
a release build is attempted without these files. Signature schemes **v2 and v3** are
enabled (`enableV2Signing`, `enableV3Signing`): `apksigner` confirms `v2: true`,
`v3: true`. Both items are listed in `.gitignore`: **do not commit them, and back them
up** (encrypted vault, offline medium). Without this key, no app update can be published.
If the key changes, the old version must be uninstalled before installing the new one.

**Encrypted backup (R1 of the audit report)**: a backup archive of the key was created
outside the project: `C:\Users\<user>\Documents\DebitReseau-keystore-backup-2026-12-20.tar.enc`
(TAR containing `keystore/release.jks` and `keystore.properties`, encrypted with
AES-256-CBC using PBKDF2-HMAC-SHA256, 600,000 iterations). The passphrase was handed to
the user at delivery; it is not stored anywhere in the project. To restore the key:

```powershell
openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 -in DebitReseau-keystore-backup-2026-12-20.tar.enc -out backup.tar
tar -xf backup.tar
```

Move the archive to a medium separate from the PC (encrypted USB drive, restricted cloud
vault) and keep the passphrase in a password manager: without it, the backup is unusable;
without the key, no further update is possible.

## Tests and verifications performed

| Check | Result |
|---|---|
| `testDebugUnitTest` | **70 tests, 0 failures** — pure JUnit (52): `SpeedCalculatorTest` 12, `SpeedFormatterTest` 9, `AppPrefsTest` 3, `SecurityHygieneTest` 3, `OverlayGeometryTest` 5, `OverlayDragStateTest` 5, `GraphBufferTest` 7, `OverlayEnableFlowTest` 5, `BootStartPolicyTest` 3; Robolectric (18): `AppPrefsRobolectricTest` 4, `BootReceiverTest` 5, `CheckableCardLayoutTest` 4, `NotificationFactoryTest` 4, `BrandingTest` 1 |
| `lintDebug` / `lintVitalRelease` | **0 errors**; 9 remaining non-blocking warnings, unchanged in 1.8, 1.8.1, 1.9.0 and 1.9.1 (reading the `status_bar_height` system resource to position the pill, pill inflation without a parent, nested weights in notification layouts, monochrome icon declared only in v33) — the “unused `card` color”, “unused `overlay_bg` color” and “10 sp badge” warnings were fixed in 1.6 |
| `assembleRelease` (R8 + resource shrinking) | **OK** with `compileSdk`/`targetSdk` **36** (Android 16) — 1.9.1 APK of **76,793 bytes** (`versionCode=12`, `versionName=1.9.1`, non-debuggable) |
| Signature (`apksigner verify --verbose --print-certs`) | **OK**, schemes **v2 = true and v3 = true** (v1 = false); `CN=Debit Reseau, OU=Sideload, O=Debit Reseau, L=Personnel, C=FR`; certificate SHA-256 `cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91` |
| Alignment (`zipalign -c -P 16 4`) | **OK** |
| Permissions of the final APK | `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SYSTEM_ALERT_WINDOW`, `HIDE_OVERLAY_WINDOWS`, `fr.debitreseau.indicateur.permission.INTERNAL_STATE` (signature) — no network permission; unchanged in 1.8, 1.8.1, 1.9.0 and 1.9.1 |
| Hardened manifest (1.8, unchanged in 1.8.1, 1.9.0 and 1.9.1) | `allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules` present; `BootReceiver exported=false`; `SpeedService exported=false`; `MainActivity exported=true` (launcher only); 0 providers; non-debuggable; `HIDE_OVERLAY_WINDOWS` declared; no dangerous attribute (`debuggable`, `testOnly`, `usesCleartextTraffic`, `grantUriPermissions`, `requestLegacyExternalStorage`, `directBootAware` absent); unchanged since 1.5 |
| Lock screen (1.4) | Channel `debit_reseau_indicateur_v3` + notification in `VISIBILITY_PRIVATE`; old `v1`/`v2` channels deleted on start |
| Anti-tapjacking (1.5) | API 31+: `window.setHideOverlayWindows(true)` + normal permission `HIDE_OVERLAY_WINDOWS`; API 26–30: `filterTouchesWhenObscured="true"` on the root and the interactive controls (**12 occurrences** in `activity_main.xml`, unchanged in 1.8.1, 1.9.0 and 1.9.1) |
| Confined pill (1.5) | `OverlayGeometry.verticalBounds()`: bounds between the bottom of the status bar/notch and the top of the navigation bar (placement, drag, remembered position, rotation) |
| Offensive reconnaissance of the APK (1.9.1) | 42 entries, a single `classes.dex` (46,320 bytes, 576 extracted ASCII strings): **0 secret / URL / token / key / test class / WebView / native code** (9 base64-like regex hits reviewed as class descriptors, not secrets); no former brand string and no literal “Pouls” in the DEX — the pill title now resolves `R.string.app_name`, and the resource table contains “Pouls”; no occurrence of Robolectric, AndroidX Test, JUnit or WebView in the archive; no `keystore`, `.jks`, `.properties` (apart from Gradle metadata), nor R8 mapping in the archive; no native library; `CheckableCardLayout` and `SpeedGraphView` kept in `aapt_rules.txt` for XML inflation |
| 1.6 optimizations | `PendingIntent` and notification action cached (no more rebuilding per update), pill drag bounds computed once per gesture, text written only when it changes, allocation-free graph drawing in `onDraw()`, 2 unused resources removed |
| 1.7 redesign and effects | Pastel “soft slate” palette (text contrast ≥ 4.5:1), 15×15 mosaic icon (225 cubes, 41 shades) + 22 beveled cubes + dedicated monochrome layer; opening effects on cold launch only, disabled if system animations are off, pulse stopped in `onPause()`, allocation-free graph in `onDraw()`, no new permission |
| 1.8 ergonomics and accessibility | “Notification de débit” card first, header badge driven by the real state (pulsing dot only when active and visible), 3 `CheckableCardLayout` cards (switch role, `isChecked`, `stateDescription` “Activé”/“Désactivé” API 30+, full `contentDescription`, visual `Switch` hidden from accessibility), segments ≥ 48 dp without `singleLine` + spoken descriptions and selected state, persistent permission messages (Toasts kept), “Mesure…” before the first reading, 12 sp micro-labels, `dimens.xml` / `values-sw600dp` tokens, “Avancé” section, collapsible notes; tests raised to 69 in 1.8.1 (0 failures), lint 0 errors / 9 warnings unchanged; no new permission, manifest unchanged |
| 1.8.1 internal refactoring | `NotificationFactory` (channel + notification, day/night colors in resources), `IndicatorController`/`BootStartPolicy`, `OverlayEnableFlow` (single start after notification permission), `OverlayGeometry`/`OverlayDragState`, `GraphBuffer`, `PreviewController`, `bindCheckableCard`; `indicatorRequested` with `"enabled"` key kept; Robolectric as a test dependency only (0 classes in the APK); no functional, permission, manifest or signature change |
| 1.9.0 branding release | Display-name only: launcher label, notification title, floating-pill window title, app header/subtitle/footer and showcase site become **Pouls** (“Le pouls de votre réseau” / “The pulse of your network”); package `fr.debitreseau.indicateur`, namespace, theme name, preferences file, notification channel IDs, `INTERNAL_STATE` permission, 7 permissions, hardened manifest, 12 `filterTouchesWhenObscured` attributes, signing key/certificate subject and 69 tests unchanged; no functional change |
| 1.9.1 review corrections | Full SHA-256 in both showcase heroes; canonical language-switch URLs (`fr/` and `../`); French glossary aligned to “pastille flottante”; overlay title uses `getString(R.string.app_name)`; footer uses `R.string.footer` (`Version %1$s`) filled from `PackageManager` `versionName`; `NotificationFactoryTest` asserts literal “Pouls”; new `BrandingTest` (1 Robolectric test); `tools/check_showcase.py` validates section parity, local links/assets, canonical switches and APK/SHA-256 parity; 70 tests (0 failures), lint 0 errors / 9 warnings unchanged; same package, 7 permissions, manifest, 12 anti-tapjacking attributes, signing key and certificate subject; no functional or security-model change |
| Dynamic pentest tool | `tools/pentest-adb.ps1` (expected version 1.9.1): PowerShell syntax validated (0 errors), clean exit without a device (code 2); T01–T09 ready to run |
| Distribution checksums | `dist/SHA256SUMS.txt`: APK 1.9.1 + certificate + subject + v2/v3 schemes |
| SHA-256 of `dist/Pouls-1.9.1.apk` | `8826DBE79B095B087DFC2449A3E894C262A5B9EB22BA99763D4AFF15A97D0684` |
| Audit and pentest | Full reports in [`SECURITY_AUDIT.md`](SECURITY_AUDIT.md): campaign 1 (SEC-01 to SEC-07), **aggressive pentest** (section 8: SEC-08 to SEC-14, CVSS severities, 1.5 fixes) — **0 critical or high vulnerability** |

**Tests on a real device** (Samsung Galaxy A15 5G, SM-A156U1, Android 15 / One UI 7,
via wireless debugging):

- **Version 1.1 installed and verified**: notification permission granted;
  `SpeedService` in the foreground (`isForeground=true`, type `0x40000000` =
  `specialUse`); channel `debit_reseau_indicateur_v2` (`mImportance=3` DEFAULT,
  `mSound=null`, `mVibrationEnabled=false`, `mLights=false`, `mShowBadge=false`),
  old importance-2 channel deleted. **Expanded shade**: the speed notification card
  is the **first card**, just below the time and date, and shows
  `↓ 4,4 Ko/s` and `↑ 3,5 Ko/s` (screenshot). The notification text changes
  every second (`↓ 134 Ko/s · ↑ 2,4 Ko/s` → `↓ 248 Ko/s · ↑ 5,6 Ko/s` →
  `↓ 1,2 Mo/s · ↑ 23,4 Ko/s`). The small `↓↑` icon is visible in the status bar,
  to the right of the time. App screen verified in dark theme (old 1.0/1.1 layout).
- **Versions 1.2 to 1.9.1**: built, tested (69 tests in 1.8.1 and 1.9.0, 70 in 1.9.1) and analyzed (lint, signature,
  permissions, manifest, content, decompilation) successfully. **Not yet installed on the
  phone**: wireless debugging pairing failed (expired pairing codes, TLS connection
  refused) at delivery time. Still to be validated on the device: the rendering of the
  pastel “soft slate” theme and the new mosaic icon, the opening effects (fade/zoom,
  staggered reveal of the 11 sections, graph trace, mint dot pulse limited to the active
  state) and their behavior with system animations disabled, the mini-graph, the
  segmented selectors, enabling the floating pill and its confinement between the system
  bars, the permission request sequence, hiding speeds on the lock screen and overlays on
  the app screen, restart after reboot with the non-exported `BootReceiver`, and the
  dynamic test campaign in Appendix C of `SECURITY_AUDIT.md` (D1–D14) — automated by
  `tools/pentest-adb.ps1` (T01–T09).
- **Points to check specifically in 1.8** (added by the UI/UX audit): header badge
  “INDICATEUR ACTIF” / “INDICATEUR ARRÊTÉ” synchronized with the service, TalkBack reading
  of the three switch cards (“Notification de débit”, “Pastille flottante”, “Avancé →
  Relancer au démarrage”) as a single checked/unchecked *switch*, 48 dp segments at
  100–200 % text size with “Sélectionné”/“Non sélectionné” announcement, persistent
  subtitle “Autorisation requise” / “Notifications désactivées”, “Mesure…” display during
  the ~350 ms of the first reading, notes collapsed by default then expanded, 80 dp
  margins on tablet (`sw600dp`).
- **1.8.1 non-regression** (internal refactoring, no visible change expected): indicator
  start/stop, notification permission request (single service start), pill (drag,
  rotation, remembered position), mini-graph, notification (day/night colors from
  resources), restart on boot and after update.
- **1.9.0 non-regression** (branding only, no functional change expected): launcher label
  “Pouls”, app header “Pouls” and subtitle “Le pouls de votre réseau”, notification title
  “Pouls”, floating-pill window title “Pouls”, footer “Version 1.9.0”; the update installs
  over 1.8.1 with the same signing key.
- **1.9.1 non-regression** (review corrections): the full SHA-256 is visible in both heroes,
  language switches point to canonical `fr/` and `../`, French labels use “pastille flottante”,
  the pill title resolves to “Pouls”, the footer displays “Version 1.9.1” read from the
  installed package, and the update installs over 1.9.0 with the same signing key.
- The emulator in this environment cannot start (no hypervisor driver, no administrator
  rights); visual tests go through the real phone.

## Troubleshooting

- **Cannot install 1.9.1 over 1.0, 1.1 or 1.2** (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`
  or “App not installed”): the signatures differ (debug key → dedicated release key).
  Uninstall the old version, then install 1.9.1. Subsequent updates
  (1.3/1.4/1.5/1.6/1.7/1.8/1.8.1 → 1.9.0 → 1.9.1 and later) will work normally, without uninstalling.
- **Speeds do not appear on the lock screen**: this is intentional (`v3` channel and
  `VISIBILITY_PRIVATE` notification). The system shows hidden content while the phone is
  locked; the values return as soon as it is unlocked.
- **The floating pill disappears when I open the app**: this is also intentional
  (anti-tapjacking protection: `setHideOverlayWindows` hides all floating windows,
  including ours, above the Pouls screen). It reappears as soon as you leave the
  app or return to the home screen.
- **The indicator disappears after a few minutes or after locking the phone**: some
  manufacturers (Xiaomi/HyperOS, Huawei/EMUI, Samsung One UI, Oppo, Vivo…) cut foreground
  services. Open *Settings → Apps → Pouls → Battery* and choose **Unrestricted** (or
  “Allow background activity”), and enable **Auto-start** if the option exists. On stock
  Android (Pixel, AOSP), no action is needed.
- **I don't see the speeds at the top**: in the status bar, next to the time, Android 15
  only allows an icon (`↓↑`). The numbers are in the notification, at the top of the
  shade you get by pulling the screen down, or in the **floating pill** if enabled. Check
  that the app's notifications are not turned off (*Settings → Apps → Pouls →
  Notifications*) and that the **“Indicateur de débit”** (“Speed indicator”) channel has
  not been manually set to silent, which would send it back to “Silent notifications” at
  the very bottom of the shade.
- **The floating pill does not appear**: check *Settings → Apps → Pouls → Display
  over other apps* (or *Allow display over other apps*). On Android 15, if the option is
  greyed out for an app installed outside the Play Store, open *Settings → Apps → Pouls*,
  the **⋮** menu at the top right → **Allow restricted settings**, then try
  again. The pill only appears if the indicator is active (enabling the pill turns it on
  automatically) and cannot cover the status bar.
- **The pill has been moved too high / too low**: it moves with your finger and always
  stays within the screen limits; its position is remembered. To put it back at the top
  right, clear the app's data (this also resets the settings).
- **Nothing appears in the shade**: check that the app's notifications are not turned off
  and that the indicator is active (“Notification de débit” card).
- **The notification was swiped away**: it comes back by itself as soon as the service
  is active; otherwise, restart the indicator from the app.
- **The displayed speed seems different from another meter's**: the app measures the
  **device-wide traffic** (Wi-Fi, mobile data, VPN) as reported by the kernel, smoothed
  over a few seconds. A per-app meter or a carrier meter does not measure the same thing.
- **Bits or bytes**: speed in bits (`Mb/s`) is convenient for comparing with an Internet
  plan (1 Mo/s = 8 Mb/s); bytes mode (`Mo/s`) matches the actual size of downloaded files.

## Known limitations

- The speed is **device-wide**, not per app.
- In the status bar, only the **`↓↑` icon** is visible next to the time; the numbers are
  in the notification (at the top of the shade) and, optionally, in the floating pill.
  The pill cannot cover the status bar or the clock.
- The app screen is in **pastel dark theme only** (design choice); the notification, for
  its part, matches the system light/dark theme.
- The interface and the notification are in **French only**.
- The `specialUse` service type and the `SYSTEM_ALERT_WINDOW` permission are suitable for
  personal (sideload) use. For distribution on the Play Store, the use of `specialUse`
  will need to be declared in the security section of the Play Console form; the floating
  pill is optional and the app works without it.
- Restart on boot and survival against aggressive power managers depend on the
  manufacturer.
- Android 8.0 (API 26) is the minimum; dark navigation bar icons are not supported by
  Android 8.0, a dark scrim is used instead.
