# Security audit report — Pouls (Android)

> **Pouls** is the display name adopted in version 1.9.0. The package
> (`fr.debitreseau.indicateur`), technical identifiers, backup archive names and signing
> certificate keep their historical “Debit Reseau” / `debitreseau` names. Earlier sections
> and release records are preserved as historical facts.

| | |
|---|---|
| **Engagement type** | Defensive security audit (white-box “pentest”): code review, release APK analysis, attack surface mapping, fixes, re-verification |
| **Date** | December 20, 2026 (audit and pentest); updates on December 22, 2026 (version 1.6), December 23, 2026 (versions 1.7, 1.8 and 1.8.1), December 24, 2026 (version 1.9.0) and December 25, 2026 (version 1.9.1) |
| **Audited target** | `fr.debitreseau.indicateur` version **1.2** (versionCode 3, 55,137 bytes, SHA-256 `25C9E70070ECE4FF79B4CA1B46D0FBB19C8D1B2326F82F2EB0A34D07E27837D4`) |
| **Fixed versions delivered** | **1.3** (versionCode 4, 55,929 bytes, SHA-256 `700BC5AC2D8BA29D7F07310B1A96C11E94D1EBABD1588FBB3CF9F8140C45FF24`): fixes SEC-01 to SEC-04. **1.4** (versionCode 5, 56,229 bytes, SHA-256 `602F4752CE291E9AFEE7870E379C2E8E4DF3AD56DEA5C0DCCD32550E63616ADB`, compileSdk/targetSdk 36): treatment of residual risks (SEC-05, SEC-06, R1, R6, R8). **1.5** (versionCode 6, 61,033 bytes, SHA-256 `71B3FDD0383299E2485290461F42ABA65FB4FB0E66CAEBD1C7456D005EFE88A8`, v2+v3 signature): **aggressive pentest** — fixes SEC-08 to SEC-10 (section 8). **1.6** (versionCode 7, 64,117 bytes, SHA-256 `AD2F93A7BB95038B4FCEDAB923315D822F7CFD5EA4665FC7CF4FFF12152E8001`, v2+v3 signature): visual improvements and optimization, **with no change to the security model** (static checks re-run, section 8.7). **1.7** (versionCode 8, 70,377 bytes, SHA-256 `0E7D99E725DFF1D39F9FEE13FC582CC41C4CB05807830B91C68CFE19962193C6`, v2+v3 signature): pastel “soft slate” visual redesign, cube-mosaic launcher icon and opening effects, **with no change to the security model** (static checks re-run, section 8.8). **1.8** (versionCode 9, 75,253 bytes, SHA-256 `8B2E153C9741D26F2EFA53B8D89F4C79DBDD5DE45EE659CEF1AB3469ACD2DFB8`, v2+v3 signature): ergonomics and accessibility (toggle cards `CheckableCardLayout`, described 48 dp segments, actual status, persistent messages, « Mesure… » (“Measuring…”), `dimens.xml` tokens, collapsible notes), **with no change to the security model** (static checks re-run, section 8.9). **1.8.1** (versionCode 10, 76,437 bytes, SHA-256 `C9F3B8BB7295CAB775DA9AB9743DEF403D31994AB34EE3003A675E130B5DA4A6`, v2+v3 signature): internal refactoring (“wave 2”) — `NotificationFactory` (day/night colors in resources), `IndicatorController`/`BootStartPolicy`, `OverlayEnableFlow`, `OverlayGeometry`/`OverlayDragState`, `GraphBuffer`, `PreviewController`, `bindCheckableCard`, `indicatorRequested` (legacy `"enabled"` key preserved) — **with no functional or security-model change**; 69 tests (Robolectric as a test dependency only, absent from the APK); static checks re-run (section 8.10). **1.9.0** (versionCode 11, 76,457 bytes, SHA-256 `F45AB3B951A26C18F88B2E2F6DEBBB50EA5F21B0F6A648D245406367573F9C45`, v2+v3 signature): branding-only release — display name **Pouls** (“Le pouls de votre réseau” / “The pulse of your network”); package `fr.debitreseau.indicateur`, namespace, manifest, permissions, signing key/certificate and 69 tests unchanged, **with no functional or security-model change**; static checks re-run (section 8.11). **1.9.1** (versionCode 12, 76,793 bytes, SHA-256 `8826DBE79B095B087DFC2449A3E894C262A5B9EB22BA99763D4AFF15A97D0684`, v2+v3 signature): maintenance release with the review corrections — full SHA-256 in both showcase heroes, canonical language-switch URLs, aligned French “pastille flottante” glossary, overlay title from `R.string.app_name`, footer version from the installed `versionName`, `BrandingTest` and the showcase/checksum checker; package `fr.debitreseau.indicateur`, namespace, manifest, 7 permissions, signing key/certificate and 12 anti-tapjacking attributes unchanged, 70 tests, **no change to the security model**; static checks re-run (section 8.12). |
| **Context** | User's personal application, installed on their own phone (Samsung Galaxy A15 5G, Android 15). Tests authorized, strictly limited to this application and this device. |
| **Excluded scope** | Server/web, third-party accounts, other applications on the phone, home Wi-Fi network. |

## 1. Executive summary

Pouls is a **fully offline** application: it requests no network permissions
(`INTERNET`, `ACCESS_NETWORK_STATE`), opens no sockets and only reads local kernel counters
(`TrafficStats`). Its attack surface is therefore **very small**, and no critical or high
finding was identified.

The audit nevertheless identified **four weaknesses** (1 medium, 3 low) in the application's
configuration and release pipeline, all **fixed in version 1.3**; two “informational” watch
items (SEC-05, SEC-06) were **hardened or fixed in version 1.4**, and an environment-related
hygiene risk from the troubleshooting setup was eliminated (SEC-07):

| ID | Severity | Vulnerability | CWE | Status |
|---|---|---|---|---|
| SEC-01 | Low | Android backup enabled (`allowBackup="true"`) | CWE-200 / CWE-530 | **Fixed** in 1.3 |
| SEC-02 | Low | Internal state broadcast not protected by a permission on Android 8–12L | CWE-925 / CWE-927 | **Fixed** in 1.3 |
| SEC-03 | Medium | Release APK signed with the debug key | CWE-321 / CWE-798 | **Fixed** in 1.3 |
| SEC-04 | Low | `BootReceiver` receiver exported unnecessarily | CWE-926 | **Fixed** in 1.3 |
| SEC-05 | Informational | Optional overlay: residual tapjacking risk | CWE-1021 | **Hardened** in 1.4 |
| SEC-06 | Informational | Speeds visible on the lock screen | CWE-200 | **Fixed** in 1.4 |
| SEC-07 | Informational (environment) | Temporary cleartext HTTP installation server | CWE-668 | **Eliminated** |

**Audit limitation**: dynamic tests on the phone (intrusion attempts via ADB from a third-party
application or a shell) could not be carried out: wireless debugging pairing failed at the time
of the audit. Verification of versions 1.3 through 1.9.1 is therefore **static** (source code,
merged manifest, APK, signature, lint, unit tests, decompilation); the dynamic campaign is
provided in Appendix C and automated by `tools/pentest-adb.ps1`, ready to be run as soon as an
ADB connection is restored. Version 1.6 is a visual and performance update, version 1.7 a visual
redesign (pastel palette, mosaic icon, opening effects), version 1.8 an ergonomics and
accessibility update (`CheckableCardLayout` view, TalkBack semantics, persistent messages) and
version 1.8.1 an internal refactoring (no visible functional change), version 1.9.0 a
display-name-only branding release (**Pouls**) and version 1.9.1 a maintenance release with
review corrections: in every case the security model is unchanged (same permissions, same
manifest, same key) and the static checks were re-run (sections 8.7, 8.8, 8.9, 8.10, 8.11
and 8.12).

**Campaign 2 — aggressive pentest (section 8)**: a second, offense-oriented campaign
(APK extraction/decompilation, secret hunting in the DEX, enumeration of entry points, Intent
fuzzing, review of the signature, overlay and metadata) was conducted against version 1.4. It
identified **three additional weaknesses** — residual tapjacking on Android 8–11 (low, estimated
CVSS 3.3), insufficient confinement of the floating pill to usable areas (robustness, low),
signature without the v3 scheme (informational) — **all fixed in version 1.5**, and revealed
**no secrets, no URLs, no hidden components, no critical or high-severity flaw**.

| ID | Severity | Vulnerability | CWE | Status |
|---|---|---|---|---|
| SEC-08 | Low (CVSS ≈ 3.3) | Tapjacking possible on Android 8–11 (API 26–30): `setHideOverlayWindows` only exists from API 31 | CWE-1021 | **Fixed** in 1.5 (`filterTouchesWhenObscured`) |
| SEC-09 | Low (robustness) | Floating pill could be dragged under the status bar or onto the navigation bar | CWE-693 (defense in depth) | **Fixed** in 1.5 (system bounds) |
| SEC-10 | Informational | APK signed with the v2 scheme only, with no v3 proof of key possession | CWE-345 | **Fixed** in 1.5 (v3 signing enabled) |

## 2. Threat model and methodology

### Assets to protect

- The application's **settings** (frequency, unit, enabled state, pill position) —
  non-sensitive data.
- **Service integrity** (indicator, notification, floating pill): only the user should be able
  to start, stop or configure it.
- **Installed application integrity** (update channel, signature).
- **User privacy**: the application must not exfiltrate any data and must not act as an attack
  vector for the rest of the phone.

### Attacker assumptions

| # | Attacker | Assumed capabilities |
|---|---|---|
| A1 | Malicious unprivileged third-party application installed on the phone | Can start exported activities, send broadcasts, probe components, display overlays, read shared files |
| A2 | Attacker with ADB access / physical access to the unlocked phone | `adb shell` (UID `shell`), backups, APK installation |
| A3 | Network attacker (Wi-Fi, carrier, DNS) | Interception, injection, rogue servers |
| A4 | Third-party application displaying an overlay on top of Pouls | Tapjacking / clickjacking |
| A5 | Attacker in the distribution chain | APK replacement, fake update |

### Methodology

1. Manual review of the entire Kotlin codebase (7 files, ~1,200 lines) and resources.
2. Analysis of the merged manifest and release APK: `apkanalyzer manifest print`,
   `aapt2 dump badging / permissions / xmltree`, `apksigner verify --verbose --print-certs`,
   `zipalign -c`.
3. Android Lint static analysis (`lintDebug`, `lintVitalRelease`).
4. JVM unit tests (70 tests in 1.9.1, 69 in 1.9.0: pure JUnit and Robolectric, the latter as a test dependency
   only) for calculation logic, formatting, preferences, geometry, graph, permissions,
   notification and accessibility.
5. Mapping of entry points (exported components, `PendingIntent`, broadcasts,
   dynamic receivers, implicit `Intent`s, preferences file, overlay).
6. Applying fixes, rebuilding, re-verifying artifacts.
7. Writing this report; dynamic campaign recorded in Appendix C.

Reference frameworks used as a reading grid: OWASP **MASVS** / **MASTG** (without claiming
certification), the **CWE** catalog, Android 15 best practices (behavior of exported components,
immutable `PendingIntent`s, overlay restrictions).

## 3. Attack surface (state after fixes, versions 1.3 and 1.4)

### Declared components

| Component | Type | `exported` | Protections | Comment |
|---|---|---|---|---|
| `MainActivity` | Activity | `true` (required for the launcher) | No `intent-filter` other than `MAIN/LAUNCHER`, no extras/deep links processed | A third-party app can only open the screen, with no input data |
| `SpeedService` | Foreground service | `false` | Not exported; internal commands `ACTION_START/STOP/REFRESH/REPOST` | Inaccessible to other applications |
| `BootReceiver` | Receiver | **`false`** (1.3) | Not exported; filter limited to `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED` (system-protected broadcasts) + action allowlist in the code | Only the system can trigger it |
| Content providers | — | — | None | No `ContentProvider`, no `AppWidget`, no `TileService` |
| `stateReceiver` (dynamic) | Receiver registered at runtime | n/a | Android 13+: `RECEIVER_NOT_EXPORTED`; Android 8–12L: **signature** permission `INTERNAL_STATE` + `setPackage` | State broadcast strictly internal (SEC-02) |
| `screenReceiver` (dynamic) | Receiver registered at runtime | n/a | Android 13+: `RECEIVER_NOT_EXPORTED`; listens to `SCREEN_ON/OFF` (system-protected broadcasts) | No incoming data |

### Permissions

| Permission | Type | Purpose | Assessment |
|---|---|---|---|
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Normal | Persistent indicator service | Minimal |
| `POST_NOTIFICATIONS` | Runtime (Android 13+) | Display the notification | Requested from the user; denial handled |
| `RECEIVE_BOOT_COMPLETED` | Normal | Optional restart on boot | Optional, can be disabled |
| `SYSTEM_ALERT_WINDOW` | **Special** | Optional floating pill | Explicit opt-in, disabled by default (SEC-05) |
| `fr.debitreseau.indicateur.permission.INTERNAL_STATE` | Signature (self-granted) | Protect the internal state broadcast | No effect for third parties |
| ~~`INTERNET`, `ACCESS_NETWORK_STATE`~~ | — | **Absent** | No network exfiltration possible |

### Other entry points

| Vector | State | Detail |
|---|---|---|
| `PendingIntent` | 3 (`contentIntent`, `stopIntent`, `repostIntent`) | All **explicit** (target class) and **`FLAG_IMMUTABLE`**; no mutable data |
| Implicit `Intent`s | Only to system settings screens (`ACTION_APP_NOTIFICATION_SETTINGS`, `ACTION_MANAGE_OVERLAY_PERMISSION`, `ACTION_APPLICATION_DETAILS_SETTINGS`) with a `package:` URI | No sensitive outgoing implicit `Intent` |
| Storage | `SharedPreferences` in private mode (`MODE_PRIVATE`): enabled state, frequency, unit, restart-on-boot, pill state/position | No sensitive data, no token, no identifier |
| Backup | `allowBackup="false"`, `fullBackupContent="false"`, `dataExtractionRules` excluding everything | No extraction via cloud backup / device transfer / `adb backup` |
| WebView / dynamic code | Absent | No `WebView`, no `DexClassLoader`, no reflection, no native library, no `Runtime.exec` |
| Logging | None | No `Log.*`, no standard output |
| Third-party components | None (apart from `kotlin-stdlib`; JUnit, Robolectric 4.15.1 and AndroidX Test as test dependencies only, absent from the APK) | No AndroidX at runtime, no advertising/analytics SDK, no tracker |
| Overlay | `TYPE_APPLICATION_OVERLAY`, `FLAG_NOT_FOCUSABLE`, `FLAG_NOT_TOUCH_MODAL`, `FLAG_LAYOUT_IN_SCREEN`, 90% opaque background, non-pass-through | Opt-in; removed when the indicator stops or if the permission is revoked; hidden above the application screen (1.4) |
| Lock screen | Channel `debit_reseau_indicateur_v3` + notification in `VISIBILITY_PRIVATE` | Speeds hidden while the phone is locked (1.4) |
| Anti-tapjacking | `HIDE_OVERLAY_WINDOWS` (normal) + `window.setHideOverlayWindows(true)` (API 31+) | Third-party floating windows (and the pill) are hidden on the application screen (1.4) |
| Release signature | Dedicated RSA 4096 key, aligned APK, v2 scheme | 1.3 (SEC-03) |

## 4. Vulnerability details and fixes

### SEC-01 — Android backup enabled (Low) — **Fixed**

- **Finding (1.2)**: `android:allowBackup="true"` in the manifest. Preferences could be included
  in cloud backups (Google), device transfers and, depending on the Android version, extraction
  via `adb backup`. No sensitive data is present (settings, pill position), but this backup
  provides no benefit to the user and violates the principle of minimization.
- **CWE**: CWE-200 (information exposure), CWE-530 (sensitive data in a backup file).
- **Fix (1.3)**:
  - `android:allowBackup="false"` and `android:fullBackupContent="false"`;
  - `android:dataExtractionRules="@xml/data_extraction_rules"` excluding `root`, `file`,
    `database`, `sharedpref` and `external` for `cloud-backup` and `device-transfer` (Android 12+).
- **Post-fix evidence** (`aapt2 dump xmltree` on the 1.3 APK):
  `allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules=@0x7f080000`.

### SEC-02 — Internal state broadcast not protected by a permission (Low) — **Fixed**

- **Finding (1.2)**: on Android 8 through 12L (API 26–32), `MainActivity` registered `stateReceiver`
  without a permission parameter (`registerReceiver(receiver, filter)`). The broadcast was already
  package-limited (`setPackage(packageName)`) and its only effect was to re-read local settings
  to refresh the UI: **no actual impact**. An auditor nevertheless notes that only the `setPackage`
  restriction prevented a third-party application from sending a spoofed broadcast; the
  `RECEIVER_NOT_EXPORTED` flag only exists from Android 13 onwards.
- **CWE**: CWE-925 (improper verification of a broadcast sender), CWE-927 (use of implicit
  communication APIs).
- **Fix (1.3)**:
  - declaration of an internal **signature**-level permission:
    `<permission android:name="fr.debitreseau.indicateur.permission.INTERNAL_STATE" android:protectionLevel="signature"/>`
    + matching `<uses-permission>`;
  - `SpeedService.notifyStateChanged()` sends via
    `sendBroadcast(intent.setPackage(packageName), PERMISSION_INTERNAL_STATE)`;
  - on API < 33, `MainActivity` registers the receiver with
    `registerReceiver(receiver, filter, PERMISSION_INTERNAL_STATE, null)`; on API 33+, the
    `RECEIVER_NOT_EXPORTED` flag is kept.
- **Effect**: only applications signed with the same key (therefore only the application itself)
  can send or receive this broadcast. Third-party applications are rejected by the system
  (`SecurityException`) even if they know the action and the package name.
- **Post-fix evidence**: 1.3 manifest — permission `INTERNAL_STATE` with
  `protectionLevel=0x2` (signature) and `uses-permission`; lint with no error; unit tests
  unchanged (16/16).

### SEC-03 — Release APK signed with the debug key (Medium) — **Fixed**

- **Finding (1.2)**: `signingConfig = signingConfigs.getByName("debug")`. The release APK was
  signed with the debug key (`CN=Android Debug`, SHA-256
  `c25b55a423bdaa360f4a79099b2973fc04e194a3f03721f6e3a3ba065e8730d5`; the debug keystore is
  protected by the standard `android` password and is not intended for distribution).
  If this key leaks, an attacker can produce an APK signed with the same identity and offer it as
  an update. For strictly personal use, the practical risk remains limited, hence the “medium”
  severity.
- **CWE**: CWE-321 (hard-coded cryptographic key / weak protection), CWE-798
  (default credentials), MASVS category “resilience / signing”.
- **Fix (1.3)**:
  - generation of a **dedicated PKCS#12 keystore**: `keystore/release.jks`, alias `debit-reseau`,
    **4096-bit** RSA, SHA384withRSA, validity 10,000 days, subject
    `CN=Debit Reseau, OU=Sideload, O=Debit Reseau, L=Personnel, C=FR`;
  - random 32-character password (generated by `RandomNumberGenerator`), stored only in
    `keystore.properties` (outside the repository, added to `.gitignore` along with `keystore/`);
  - `app/build.gradle.kts` loads `keystore.properties` and signs the release with the `release`
    configuration; a guard task fails with an explicit message if the secrets are missing during
    a release build.
- **Post-fix evidence** (`apksigner verify --print-certs` on the 1.3 APK):
  `CN=Debit Reseau, OU=Sideload, O=Debit Reseau, L=Personnel, C=FR`,
  SHA-256 fingerprint `cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91`;
  v2 verification `true`; `zipalign` OK.
- **Operational consequence**: the signing key change prevents a direct update from version
  1.1/1.2 (debug-signed) to 1.3. **Uninstall the old version once before installing 1.3**
  (settings, which are not sensitive, are reset).
- **Watch item**: `keystore/release.jks` and `keystore.properties` must be backed up in a safe
  place. Without them, it will be impossible to publish an update to the application (Android
  requires the same key).

### SEC-04 — `BootReceiver` exported unnecessarily (Low) — **Fixed**

- **Finding (1.2)**: `android:exported="true"`. The code already filtered actions
  (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`) and these broadcasts are system-protected:
  exploitation was therefore already impossible. Exporting it nevertheless unnecessarily widened
  the surface targetable by a third-party application (explicit `Intent` attempts rejected by the
  system, but audit cost and noise).
- **CWE**: CWE-926 (unnecessarily exported component).
- **Fix (1.3)**: `android:exported="false"`. A non-exported receiver continues to receive
  **system** broadcasts (Android: “only the system, the application itself or applications with
  the same UID”), which covers `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED`.
- **Post-fix evidence**: 1.3 manifest — `BootReceiver exported=false`, action filter unchanged.
  (Still to be confirmed dynamically via a reboot during the Appendix C campaign.)

### SEC-05 — `SYSTEM_ALERT_WINDOW` permission / floating pill (Informational — hardened in 1.4)

- **Analysis**: the floating pill is a `TYPE_APPLICATION_OVERLAY` window which, by nature, can
  cover other applications. Such a permission is sensitive (restricted by Google Play) and could
  be used for tapjacking if hijacked.
- **Existing measures**:
  - **strict opt-in**: disabled by default, enabled only through an explicit user action followed
    by the system permission screen;
  - **non-focusable** (`FLAG_NOT_FOCUSABLE`), non-modal (`FLAG_NOT_TOUCH_MODAL`), it intercepts
    only touches that concern it (no `FLAG_NOT_TOUCHABLE` making it pass-through);
  - small visible capsule, dark background at 90% opacity, no keyboard or input;
  - removed as soon as the indicator stops, as soon as the permission is revoked, or if the system
    refuses the window (silent failure, no crash);
  - no sensitive data displayed (two speeds); no privileged action triggered by a tap (simply
    opens the application screen);
  - third-party applications are protected against touches passing through an overlay by Android
    12+ restrictions (“untrusted touch”), and ours is not pass-through.
- **Hardening (1.4)**: `MainActivity` enables `window.setHideOverlayWindows(true)` on
  Android 12+ (API 31+) and the manifest declares the normal permission `HIDE_OVERLAY_WINDOWS`
  (required by the API; without it, the call throws a `SecurityException` — lint had in fact
  flagged this before the permission was added). Consequence: for as long as the application
  screen is visible, **all non-system floating windows — including our own pill — are hidden above
  it**; the pill reappears as soon as one leaves the application. A third-party application
  therefore cannot superimpose a fake switch over the Pouls controls (anti-tapjacking).
- **Recommendation**: keep it optional; never display sensitive content in the pill; hiding
  overlays on the application screen is now active by default.

### SEC-06 — Speeds visible on the lock screen (Informational — fixed in 1.4)

- **Finding (≤ 1.3)**: the notification used `VISIBILITY_PUBLIC` and the channel was visible on
  the lock screen: the two speeds could appear on the lock screen. The data is not sensitive, but
  a glance was enough to read the phone's network activity without unlocking it.
- **Fix (1.4)**: new channel `debit_reseau_indicateur_v3` with
  `lockscreenVisibility = Notification.VISIBILITY_PRIVATE` and notification
  `.setVisibility(Notification.VISIBILITY_PRIVATE)`. The old `v1` (low importance) and `v2`
  (public visibility) channels are deleted when the service starts. On the lock screen, the
  content is hidden by the system until unlocking; the indicator remains unchanged once the phone
  is unlocked.
- **Verification**: code review (constant `CHANNEL_ID = "debit_reseau_indicateur_v3"`,
  `VISIBILITY_PRIVATE` in both places); dynamic check `dumpsys notification` planned in
  Appendix C (D12).

### SEC-07 — Temporary HTTP installation server (Environment) — **Eliminated**

- During installation troubleshooting, a `python -m http.server 8765` server was listening on
  `0.0.0.0:8765` (PC `192.0.2.11`) and serving the `dist/` folder (1.2 APK) to the whole local
  network, without TLS or authentication. It was not used and was **stopped** during the audit
  (PID 8672 killed, verified). To transfer an APK, prefer `adb install` or a trusted file share.

## 5. Compliant controls (strengths)

| Control | Result |
|---|---|
| No network permission / no network code | ✅ `INTERNET` absent, no socket, no DNS |
| No unnecessarily exposed component | ✅ non-exported service, non-exported receiver (1.3), activity limited to the launcher |
| Immutable and explicit `PendingIntent`s | ✅ `FLAG_IMMUTABLE`, explicit targets, no `FLAG_MUTABLE` |
| No sensitive implicit `Intent` | ✅ only system settings screens with a `package:` URI |
| No sensitive data stored | ✅ private preferences: 6 settings, no secrets |
| No backup/extraction | ✅ `allowBackup=false`, exhaustive extraction rules (1.3) |
| No WebView, dynamic code, native code, reflection | ✅ none |
| No logging | ✅ no `Log.*` |
| Non-debuggable, minified (R8) release with shrunk resources | ✅ `application-debuggable` absent, `isMinifyEnabled=true` |
| Third-party dependencies | ✅ none (apart from `kotlin-stdlib`; JUnit in tests only) |
| Dedicated release signature | ✅ RSA 4096, APK v2, `CN=Debit Reseau` (1.3) |
| Components protected by signature permissions | ✅ internal state broadcast (1.3) |
| Activity input surface | ✅ no extras, no deep links, no entered text |
| Injection / input validation | ✅ not applicable (no user input, no SQL, no server) |
| Overlay permission screen | ✅ uses the system screen, package-limited URI, `canDrawOverlays()` checked on return and on every refresh |

## 6. Post-fix verification (version 1.4)

| Verification | Command / source | Result |
|---|---|---|
| Unit tests | `gradlew testDebugUnitTest` | **16 tests, 0 failures** (9 + 7) |
| Lint | `gradlew lintDebug lintVitalRelease` | **0 errors**; non-blocking warnings: system resource `status_bar_height` for the pill, pill inflation without a parent, nested weights in notification layouts, unused `card` color, monochrome icon declared in v33, « TEMPS RÉEL » (“REAL TIME”) badge at 10 sp |
| Release build | `gradlew assembleRelease` | **OK** with compileSdk/targetSdk **36** (Android 16) — **56,229-byte** APK |
| Signature | `apksigner verify --verbose --print-certs` | **OK**, v2; `CN=Debit Reseau, OU=Sideload, O=Debit Reseau, L=Personnel, C=FR`; SHA-256 `cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91` |
| Alignment | `zipalign -c -P 16 4` | **OK** |
| Version | `aapt2 dump badging` | `versionCode=5`, `versionName=1.4`, `targetSdkVersion=36`, non-debuggable |
| APK permissions | `aapt2 dump badging` | `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SYSTEM_ALERT_WINDOW`, `HIDE_OVERLAY_WINDOWS`, `fr.debitreseau.indicateur.permission.INTERNAL_STATE` (signature) — no network permission |
| Manifest | `apkanalyzer manifest print` / `aapt2 dump xmltree` | `allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules` present, `BootReceiver exported=false`, `SpeedService exported=false`, `MainActivity exported=true`, `INTERNAL_STATE` at `protectionLevel=0x2` (signature), `HIDE_OVERLAY_WINDOWS` declared, no `debuggable` |
| Components | `apkanalyzer manifest print` | 1 activity, 1 service, 1 receiver, **0 providers** |
| Lock screen | Code review (1.4) | Channel `debit_reseau_indicateur_v3` in `VISIBILITY_PRIVATE`; notification `.setVisibility(VISIBILITY_PRIVATE)`; old `v1`/`v2` channels deleted at startup |
| Anti-tapjacking | Code review + manifest (1.4) | `window.setHideOverlayWindows(true)` (API 31+) + normal permission `HIDE_OVERLAY_WINDOWS`; lint flagged the initial absence of the permission, fixed before delivery |
| Distribution fingerprints | `dist/SHA256SUMS.txt` | APK fingerprint + certificate fingerprint and subject |
| APK fingerprint | SHA-256 | `602F4752CE291E9AFEE7870E379C2E8E4DF3AD56DEA5C0DCCD32550E63616ADB` |

**Dynamic tests**: not run on 1.3/1.4 (ADB pairing impossible at the time of the audit — the
phone refused the TLS connection and pairing codes expired). The ready-to-use campaign is in
Appendix C; version 1.1 of the application had been functionally validated on the Galaxy A15
(foreground service, notification at the top of the shade, real-time values). Versions 1.2, 1.3
and 1.4 have not yet been installed on the phone.

## 7. Residual risks and recommendations — treatment in version 1.4

| # | Recommendation | Priority | State after version 1.4 |
|---|---|---|---|
| R1 | **Back up** `keystore/release.jks` and `keystore.properties` (encrypted vault, offline media). Never commit them to version control or share them. | High | **Addressed**: encrypted backup created (see below); still to be copied to offline media and the passphrase kept in a password manager. |
| R2 | **Uninstall the old version** (1.1/1.2, debug-signed) before installing a 1.3/1.4 version: different signatures. | High | **To be done by the user** when installing on the phone. Versions 1.3 and 1.4 share the same dedicated key: 1.3 → 1.4 works without uninstalling. |
| R3 | Run the dynamic campaign from Appendix C (and verify that the service restarts after a phone reboot, `exported=false` of `BootReceiver`). | Medium | **Pending** a working ADB pairing; Appendix C is ready (D1–D14) and the script `tools/pentest-adb.ps1` (T01–T09) is syntax-validated, ready to run. |
| R4 | For a Play Store release: declare the use of `specialUse` (App security form) and the `SYSTEM_ALERT_WINDOW` permission (overlay policy); consider a variant without the pill if Google's review rejects it. | Medium (if published) | **Not applicable for personal use** (sideload); to be addressed before any publication. |
| R5 | Never add sensitive content to the pill; if the application evolves toward sensitive data, enable `setHideOverlayWindows(true)` and `VISIBILITY_PRIVATE`. | Low | **Addressed**: content limited to the two speeds; `setHideOverlayWindows(true)` active on the application screen (API 31+) with `HIDE_OVERLAY_WINDOWS`; notification and channel in `VISIBILITY_PRIVATE`. |
| R6 | Periodically update Kotlin, AGP and the SDK (keep up with patches). | Low | **Partially addressed**: `compileSdk`/`targetSdk` raised to **36** (Android 16), build and lint OK, obsolete-target warning gone; AGP 8.7.3 and Kotlin 2.0.21 remain to be maintained in future releases. |
| R7 | Stop launching a cleartext HTTP server on `0.0.0.0` to transfer APKs; prefer `adb install` or encrypted file sharing. | Low | **Addressed**: temporary server stopped (PID 8672 killed); no residual listening process. |
| R8 | In case of distribution to third parties, provide the APK together with its SHA-256 fingerprint and the certificate fingerprint. | Low | **Addressed**: `dist/SHA256SUMS.txt` (1.4 APK: `602F4752…616ADB`; certificate: `cb35d6b0…b87d91`). |

### Details of R1 treatment — encrypted backup of the signing key

- **Archive**: `C:\Users\<user>\Documents\DebitReseau-keystore-backup-2026-12-20.tar.enc`
  (outside the project folder, 7,200 bytes).
- **Contents**: `keystore/release.jks` and `keystore.properties` (RSA 4096 private key + alias +
  passwords), packaged as a TAR then encrypted in **AES-256-CBC** with **PBKDF2-HMAC-SHA256,
  600,000 iterations** key derivation, random salt (`openssl enc -aes-256-cbc -pbkdf2
  -iter 600000 -salt`).
- **Passphrase**: random (32 Base64 characters grouped by 4), handed directly to the user at
  delivery; it is written neither in the project, nor in this report, nor in the archive.
  Without it, the backup is unusable (which is the point).
- **Check**: an encryption → decryption round trip was performed during the audit; the SHA-256
  fingerprints of the TAR before encryption and after decryption are identical
  (`round_trip_ok=True`), then the temporary files were deleted.
- **Restore** (on a machine with OpenSSL and tar):

  ```powershell
  openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 -in DebitReseau-keystore-backup-2026-12-20.tar.enc -out backup.tar
  tar -xf backup.tar
  ```

- **Instructions**: move the `.enc` archive to media separate from the development PC
  (encrypted USB drive, restricted-access cloud vault) and record the passphrase in a
  password manager. Never send the archive and the passphrase over the same channel.

### Details of R6 treatment — Android 16 target

- `compileSdk = 36`, `targetSdk = 36` (instead of 35); SDK platform `android-36`.
- Builds `assembleRelease`, `assembleDebug`, `lintDebug`, `lintVitalRelease` and the unit tests
  ran successfully after the change; the “OldTargetApi” lint warning is gone.
- Android 16 behaviors taken into account: edge-to-edge already handled by `WindowInsets` and
  `setDecorFitsSystemWindows(false)` (API 30+), no orientation lock or resizing, no custom
  `onBackPressed` callback, no component subject to the new task restrictions. The application
  still passes lint with 0 errors.

### Details of R8 treatment — distribution fingerprints

`dist/SHA256SUMS.txt` contains: the SHA-256 fingerprint of the latest delivered version
(`Pouls-1.9.1.apk`, `8826DBE79B095B087DFC2449A3E894C262A5B9EB22BA99763D4AFF15A97D0684`),
the certificate SHA-256 fingerprint (`cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91`),
the certificate subject and the verification command (`Get-FileHash`). Anyone receiving the APK
through another channel can therefore verify its integrity and authenticity before installing
it. (Fingerprints of earlier versions remain recorded in the table at the top of the report.)

## 8. Aggressive pentest — campaign 2 (version 1.5)

### 8.1 Objective, scope, approach

Objective: move from configuration auditing to **active exploitation research** on the personal
application (now Pouls), on version 1.4 then 1.5:

- extraction and decompilation of the release APK (R8): inventory of files, DEX strings
  (secret hunting, URLs, tokens, keys, test/debug traces, hidden components);
- exhaustive enumeration of entry points (exported components, Intent filters, declared/requested
  permissions, dynamic receivers, PendingIntent, overlays, files);
- fuzzing of the exported activity via explicit Intent with hostile URIs and extras;
- attempts at protected actions from a different UID (ADB shell, UID 2000): starting the
  foreground service, explicitly targeting `BootReceiver`, spoofing the state broadcast;
- analysis of the signature, build metadata and overlay properties.

**Execution constraint**: no ADB device was paired during the campaign (the phone refused the
TLS connection and pairing codes expired). Dynamic exploits are automated in
`tools/pentest-adb.ps1` (tests T01–T09, syntax validation OK, clean “no device” output verified)
but **have not yet been run on 1.5**. All findings below are therefore based on static analysis
of the 1.4/1.5 APK, source code and manifest.

### 8.2 Offensive reconnaissance: results

| Vector searched | Reconnaissance result | Assessment |
|---|---|---|
| Secrets in the APK (keys, passwords, tokens, URLs, emails) | 358 strings extracted from `classes.dex`; **0 match** for `http(s)://`, `www.`, `password`, `secret`, `token`, `api_key`, `BEGIN …`, email addresses. No `keystore`, `.properties`, R8 mapping or test resource in the archive (37 entries: `classes.dex`, `resources.arsc`, `AndroidManifest.xml`, `res/`, build `META-INF/`, Kotlin builtins). | Nothing to report |
| Hidden / malicious code | 91 DEX classes, all from the application, Kotlin stdlib or generated by R8; **no** JUnit class, no `WebView`, `DexClassLoader`, `Runtime.exec`, `System.load`, reflection, `ClipboardManager`, `getExternalStorage` access, or native library (`.so`). | Nothing to report |
| Build metadata | `kotlin-tooling-metadata.json` (Gradle 8.10.2, Kotlin plugin 2.0.21), `app-metadata.properties` (AGP 8.7.3), `version-control-info.textproto` (`NO_SUPPORTED_VCS_FOUND`). Discloses tool versions only. | SEC-12 (info) |
| Manifest | `debuggable`/`testOnly` absent, `allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules` present, `extractNativeLibs=false`, no `usesCleartextTraffic`, `networkSecurityConfig`, `requestLegacyExternalStorage`, `grantUriPermissions`, `directBootAware`, or provider. A single exported component: `MainActivity` (launcher, `launchMode=singleTop`). | Nothing to report / SEC-11 |
| Permissions | 7 permissions, of which 6 requested (list in section 3) + 1 defined (signature); **no** network, location, storage, camera, contacts, SMS, accessibility or notification listener permission. | Nothing to report |
| Exported activity | No deep links, no extras read (`getIntent()` never called), no outgoing implicit `Intent`. Fuzzing prepared: URI `file:///data/local/tmp/pwn` + extras `OR_1=1`, `overlayEnabled=true`, `x=2147483647`, `cmd=pwned` — the activity ignores everything and opens normally (behavior expected from the code; dynamic execution T08 pending). | Nothing to report / SEC-11 |
| Service / receiver / broadcast | `SpeedService` and `BootReceiver` not exported; internal broadcast protected by signature permission (API < 33) or `RECEIVER_NOT_EXPORTED` (API 33+). No other entry point. | Nothing to report |
| Signature | v2 only on 1.4 (v1 absent, v3 absent); dedicated RSA 4096 key, SHA384withRSA, subject `CN=Debit Reseau…`. | SEC-10 (info) |
| Overlay | `TYPE_APPLICATION_OVERLAY`, non-focusable, non-pass-through, opt-in; movement bounds `0..screen height` → the pill could be dragged under the status bar or onto the navigation bar. | SEC-09 |
| Lock screen | v3 channel + `VISIBILITY_PRIVATE` (1.4): content hidden. | Nothing to report |
| Backup / debug | `allowBackup=false`, `run-as` impossible (non-debuggable release), no `adb backup` possible. | Nothing to report |

### 8.3 New findings and fixes (version 1.5)

#### SEC-08 — Residual tapjacking on Android 8 through 11 (Low — estimated CVSS 3.1: 3.3)

- **Vector**: `CVSS:3.1/AV:L/AC:L/PR:N/UI:R/S:U/C:N/I:L/A:N` (3.3, Low). Local attacker =
  third-party application installed with the `SYSTEM_ALERT_WINDOW` permission (granted by the user
  to that other application); user interaction required; impact limited to the integrity of
  non-sensitive settings.
- **Finding**: the anti-tapjacking protection added in 1.4 relies on
  `window.setHideOverlayWindows(true)`, available only from **Android 12 (API 31)**. On
  Android 8.0 through 11 (API 26–30), covered by `minSdk 26`, a third-party application holding
  `SYSTEM_ALERT_WINDOW` can draw a window over `MainActivity` and cover the switches or segments;
  a user tap can then enable/disable the indicator, the pill or restart-on-boot, or even open a
  permission screen. No sensitive data is exposed and no privileged action is triggered, hence
  the **Low** severity.
- **CWE**: CWE-1021 (Clickjacking / UI redress).
- **Fix (1.5)**: `android:filterTouchesWhenObscured="true"` is applied to the root of the screen
  (`ScrollView`) **and** to each interactive control (`row_enable`, `row_overlay`,
  `switch_enabled`, `switch_overlay`, `switch_autostart`, `seg_1s`, `seg_2s`, `seg_5s`,
  `seg_bytes`, `seg_bits`). On all Android versions, the framework ignores touch events when the
  window is obscured by an overlay (partially or totally), including on API 26–30 where
  `setHideOverlayWindows` does not exist. The 1.4 protection remains active as an additional
  defense on API 31+.
- **Verification**: 11 occurrences of `filterTouchesWhenObscured="true"` in
  `activity_main.xml` (review + build/lint OK). Dynamic test: on an Android 8–11 device,
  superimpose a test overlay on a switch and observe that the touch is ignored (to be scheduled if
  such a device is available).

#### SEC-09 — Floating pill not confined to usable areas (Low — robustness)

- **Finding**: in `SpeedService`, the pill position was bounded to `0..heightPixels` (top and
  bottom of the physical screen). The user could drag it under the status bar / notch (where it
  became invisible or unreachable, requiring clearing the application data to get it back) or
  superimpose it on the navigation bar, interfering with system gestures. On ROMs where overlays
  can sit alongside the status bar, this could also hide a system icon.
- **CWE**: CWE-693 (defense in depth — confinement of a floating window).
- **Fix (1.5)**: new function `overlayVerticalBounds(viewHeight)` which computes, from the system
  `WindowInsets` (bars + notch) on Android 11+ and from the status bar height as a fallback, the
  allowed `y` bounds: `[bottom of status bar/notch + 4 dp, top of navigation bar − pill height −
  4 dp]`. These bounds are applied to default placement, drag-and-drop (`OverlayTouchListener`),
  restoration of the saved position and realignment after rotation (`clampOverlayToScreen`).
- **Verification**: build, lint 0 errors; behavior to be confirmed visually on a device (drag the
  pill up: it stops under the status bar; down: it stops above the navigation bar).

#### SEC-10 — Missing APK v3 signature scheme (Informational)

- **Finding**: the 1.3/1.4 APK was signed only with the **v2** scheme (`apksigner`: v1=false,
  v2=true, v3=false). v2 remains sufficient for Android 8+ (minSdk 26), but the v3 scheme provides
  proof of key possession and key rotation, and is expected by modern verifiers.
- **CWE**: CWE-345 (insufficient verification of authenticity — defense in depth).
- **Fix (1.5)**: `enableV2Signing = true` and `enableV3Signing = true` in the release signing
  configuration. **Evidence**: `apksigner verify --verbose` on the 1.5 APK →
  `v2: true`, `v3: true`, v1=false, v4=false; certificate unchanged
  (`cb35d6b0…b87d91`). No impact for existing installations (same key).

### 8.4 Other observations (informational, no fix required)

| Ref. | Observation | Rationale |
|---|---|---|
| SEC-11 | `MainActivity` is exported (required for the launcher), `launchMode=singleTop`, with no empty `taskAffinity` → a theoretical task hijacking scenario (StrandHogg) remains conceptually possible. | The activity reads no extras, no deep links, displays no sensitive data and is the only screen; known StrandHogg variants have been fixed since Android 10; the residual risk is deemed negligible, and an empty `taskAffinity` could change launcher/recents behavior with no measurable benefit. |
| SEC-12 | Build metadata in the APK (Gradle/AGP/Kotlin versions). | Toolchain fingerprinting information only; no secrets. Useful to the maintainer for software inventory. |
| SEC-13 | `setHideOverlayWindows(true)` also hides the application's pill while on its own screen. | Intended behavior (anti-tapjacking); the pill reappears as soon as one leaves the application. Documented in the README. |
| SEC-14 | Speeds are not shown on the lock screen. | Intended behavior since 1.4 (`VISIBILITY_PRIVATE`), not an anomaly. |

### 8.5 Summary table of severities (campaigns 1 and 2)

| ID | Severity | CVSS 3.1 (est.) | Title | Fixed version |
|---|---|---|---|---|
| SEC-03 | Medium | ≈ 4.4–5.3 | Release APK signed with the debug key | 1.3 |
| SEC-01 | Low | ≈ 3.3 | Android backup enabled | 1.3 |
| SEC-02 | Low | ≈ 3.3 | Internal state broadcast unprotected (API < 33) | 1.3 |
| SEC-04 | Low | ≈ 3.3 | `BootReceiver` exported unnecessarily | 1.3 |
| SEC-08 | Low | 3.3 | Residual tapjacking on Android 8–11 | 1.5 |
| SEC-09 | Low (robustness) | n/a | Pill not confined to usable areas | 1.5 |
| SEC-06 | Informational | ≈ 2.4 | Speeds visible on the lock screen | 1.4 |
| SEC-05 | Informational | n/a | Optional overlay / tapjacking (API 31+) | 1.4 (hardened) |
| SEC-10 | Informational | n/a | Signature without v3 scheme | 1.5 |
| SEC-07 | Informational (environment) | n/a | Temporary cleartext HTTP server | Stopped |
| SEC-11/12 | Informational | n/a | Theoretical task hijacking; build metadata | Accepted |

**No Critical or High vulnerability** across both campaigns.

### 8.6 Verification of version 1.5

| Verification | Result |
|---|---|
| Unit tests | 16 tests, 0 failures (9 + 7) |
| Lint (`lintDebug`, `lintVitalRelease`) | 0 errors |
| Release APK | 61,033 bytes; `versionCode=6`, `versionName=1.5`, `targetSdk=36`, non-debuggable |
| Signature | v2 = **true**, v3 = **true**, v1 = false; `CN=Debit Reseau, OU=Sideload, O=Debit Reseau, L=Personnel, C=FR`; certificate SHA-256 `cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91` |
| Alignment | `zipalign -c -P 16 4` OK |
| SHA-256 of APK 1.5 | `71B3FDD0383299E2485290461F42ABA65FB4FB0E66CAEBD1C7456D005EFE88A8` |
| Permissions | identical to 1.4 + no new ones; no network permission |
| Manifest | identical to 1.4 (backup disabled, components not exported, signature `INTERNAL_STATE`, `HIDE_OVERLAY_WINDOWS`); 11 `filterTouchesWhenObscured="true"` attributes in the layout |
| Dynamic pentest tool | `tools/pentest-adb.ps1`: syntax validated (0 PowerShell parser errors), clean output with no device (code 2), ready for T01–T09 |
| Fingerprints | `dist/SHA256SUMS.txt` updated (APK 1.5 + certificate) |

### 8.7 Verification of version 1.6 (visual and performance update)

Version 1.6 adds no feature and no entry point: it polishes the interface (smoothed mini-graph,
arrow tiles, *ripple*, tabular figures, gradient pill, « RÉGLAGES » (“SETTINGS”) title) and
optimizes the service and the activity (caching of `PendingIntent`s and the notification action,
drag bounds computed once per gesture, writing text only when it changes, no allocation in
`SpeedGraphView.onDraw()`). **No change** to the manifest, permissions, signature or notification
channel.

| Verification | Result |
|---|---|
| Unit tests | 16 tests, 0 failures (9 + 7) |
| Lint (`lintDebug`, `lintVitalRelease`) | 0 errors; 9 non-blocking warnings (down from 11 in 1.5: unused `color/card` and `overlay_bg` fixed, badge changed from 10 to 11 sp) |
| Release APK | 64,117 bytes; `versionCode=7`, `versionName=1.6`, `targetSdk=36`, non-debuggable |
| Signature | v2 = **true**, v3 = **true**, v1 = false; certificate unchanged `cb35d6b0…b87d91` |
| Alignment | `zipalign -c -P 16 4` OK |
| SHA-256 of APK 1.6 | `AD2F93A7BB95038B4FCEDAB923315D822F7CFD5EA4665FC7CF4FFF12152E8001` |
| Permissions | identical to 1.5 (7 permissions of which 1 is signature-defined); no network permission |
| Manifest | identical to 1.5 (`allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules`, components not exported, signature-level `INTERNAL_STATE`, `HIDE_OVERLAY_WINDOWS`) |
| Anti-tapjacking | 11 `filterTouchesWhenObscured="true"` attributes in `activity_main.xml`, unchanged |
| Offensive reconnaissance | 41 entries in the APK, 545 strings extracted from the DEX: **0 secret, URL, token, key or embedded certificate**; no new class or library; added resources: `bg_arrow_tile_down/up`, `ripple_card`, `ripple_segment`, `overlay_bg_top` |
| Fingerprints | `dist/SHA256SUMS.txt` updated (APK 1.6 + certificate) |

### 8.8 Verification of version 1.7 (pastel redesign, mosaic icon and opening effects)

Version 1.7 changes neither the manifest, nor the permissions, nor the signature, nor the
notification channel, nor the service. It replaces the palette and the icon and adds a few
one-off UI animations (shade fade/zoom, staggered reveal of sections, drawing of the mini-graph,
pulse of the « TEMPS RÉEL » (“REAL TIME”) dot). **No new access, no new component and no new data
processing is introduced.** The effects are limited to cold launch (`savedInstanceState == null`),
respect `ValueAnimator.areAnimatorsEnabled()`, do not block display, and the pulse is stopped in
`onPause()`.

| Verification | Result |
|---|---|
| Unit tests | 16 tests, 0 failures (9 + 7) |
| Lint (`lintDebug`, `lintVitalRelease`) | 0 errors; 9 non-blocking warnings, unchanged since 1.6 |
| Release APK | 70,377 bytes; `versionCode=8`, `versionName=1.7`, `targetSdk=36`, non-debuggable |
| Signature | v2 = **true**, v3 = **true**, v1 = false; certificate unchanged `cb35d6b0…b87d91` |
| Alignment | `zipalign -c -P 16 4` OK |
| SHA-256 of APK 1.7 | `0E7D99E725DFF1D39F9FEE13FC582CC41C4CB05807830B91C68CFE19962193C6` |
| Permissions | identical to 1.6 (7 permissions of which 1 is signature-defined); no network permission |
| Manifest | identical to 1.5/1.6 (`allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules`, components not exported, signature-level `INTERNAL_STATE`, `HIDE_OVERLAY_WINDOWS`) |
| Anti-tapjacking | 11 `filterTouchesWhenObscured="true"` attributes kept in `activity_main.xml`; only addition: the `live_dot` identifier on the badge dot |
| Opening effects | Launched once only on cold start; ignored if system animations are disabled; entry animations cancelled and final state restored in `onPause()`; pulse of the mint dot cancelled and reset to scale/alpha 1 in `onPause()`; graph drawing via `clipRect` with no allocation in `onDraw()`, animator cancelled in `onDetachedFromWindow()`; no wakelock, no permission, no network access |
| Offensive reconnaissance | 42 entries in the APK, a single `classes.dex` of 40,748 bytes, 520 strings extracted: **0 secret, URL, token, key or embedded certificate**; no native library, no AndroidX/WebView class, no `keystore`/`.jks`/R8 mapping (only `META-INF/.../app-metadata.properties` generated by Gradle); resource `ic_launcher_monochrome` and identifier `live_dot` present in `resources.arsc` |
| Fingerprints | `dist/SHA256SUMS.txt` updated (APK 1.7 + certificate) |

### 8.9 Verification of version 1.8 (ergonomics and accessibility)

Version 1.8 changes neither the manifest, nor the permissions, nor the signature, nor the
notification channel, nor the service. It reorganizes the screen (« Notification de débit »
(“Data rate notification”) card first, « Avancé » (“Advanced”) section, collapsible notes), adds
UI views and resources (`CheckableCardLayout.kt`, `values/dimens.xml`,
`values-sw600dp/dimens.xml`, new labels) and drives the header badge from the actual service
state. **No new access, no new component, no new library.** The only added touch surface is the
« Relancer au démarrage » (“Restart on boot”) card (moved into « Avancé »), which like the others
receives the `filterTouchesWhenObscured="true"` filter and the accessible *switch* role.

| Verification | Result |
|---|---|
| Unit tests | 16 tests, 0 failures (9 + 7) |
| Lint (`lintDebug`, `lintVitalRelease`) | 0 errors; 9 non-blocking warnings, unchanged since 1.6 |
| Release APK | 75,253 bytes; `versionCode=9`, `versionName=1.8`, `targetSdk=36`, non-debuggable |
| Signature | v2 = **true**, v3 = **true**, v1 = false; certificate unchanged `cb35d6b0…b87d91` |
| Alignment | `zipalign -c -P 16 4` OK |
| SHA-256 of APK 1.8 | `8B2E153C9741D26F2EFA53B8D89F4C79DBDD5DE45EE659CEF1AB3469ACD2DFB8` |
| Permissions | identical to 1.6/1.7 (7 permissions of which 1 is signature-defined); no network permission |
| Manifest | identical to 1.5/1.6/1.7 (`allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules`, components not exported, signature-level `INTERNAL_STATE`, `HIDE_OVERLAY_WINDOWS`) |
| Anti-tapjacking | **12** `filterTouchesWhenObscured="true"` attributes in `activity_main.xml`: the original 11 (root + 10 controls) and the new « Relancer au démarrage » (“Restart on boot”) card (`row_autostart`), which uses `CheckableCardLayout` |
| Accessibility | `CheckableCardLayout` exposes `isCheckable`/`isChecked`/*switch* role and `stateDescription` « Activé »/« Désactivé » (“Enabled”/“Disabled”, API 30+), full `contentDescription` on the 3 cards; visual `Switch`es set to `importantForAccessibility="no"`; segments ≥ 48 dp without `singleLine`, with spoken descriptions and selected state; no new system call or permission |
| Opening effects | Unchanged in principle: cold launch only, respect for `areAnimatorsEnabled()`, cancellation/final state in `onPause()`; staggered reveal of the 11 children of `#content`; mint dot pulse limited to the active state and visible screen (`onResume()`/`onPause()`, also stopped on `syncUiFromPrefs`) |
| Offensive reconnaissance | 42 entries in the APK, a single `classes.dex` of 43,704 bytes, no native library, no `keystore`/`.jks`/R8 mapping; `aapt_rules.txt` retains the XML constructors for `CheckableCardLayout` and `SpeedGraphView`; **0 secret, URL, token, key or embedded certificate** |
| Fingerprints | `dist/SHA256SUMS.txt` updated (APK 1.8 + certificate) |

### 8.10 Verification of version 1.8.1 (internal refactoring — wave 2)

Version 1.8.1 is a structural refactoring **with no functional change**: neither the manifest,
nor the permissions, nor the signature, nor the notification channel, nor the service behavior
changes. The code is split into testable components: `NotificationFactory` (channel and
notification; notification colors in `values/colors.xml` and `values-night/colors.xml`),
`IndicatorController` + `BootStartPolicy` (start/restart), `OverlayEnableFlow` (permission state
machine, fixes the double start after notification permission), `OverlayGeometry`/`OverlayDragState`
(pill position and dragging), `GraphBuffer` (mini-graph ring buffer), `PreviewController` (preview
sampling), `bindCheckableCard`; `AppPrefs.enabled` becomes `indicatorRequested` while keeping the
legacy SharedPreferences key `"enabled"`. **No new access, no new component, no new permission,
no runtime dependency.**

| Verification | Result |
|---|---|
| Unit tests | **69 tests, 0 failures** (52 pure JUnit + 17 Robolectric) — details below |
| Lint (`lintDebug`, `lintVitalRelease`) | **0 errors**; 9 non-blocking warnings, strictly unchanged (same IDs and locations as in 1.8: `status_bar_height`, pill inflation without a parent, nested weights in notification layouts, monochrome icon in v33) |
| Release APK | **76,437 bytes**; `versionCode=10`, `versionName=1.8.1`, `targetSdk=36`, non-debuggable |
| Signature | v2 = **true**, v3 = **true**, v1 = false; certificate unchanged `cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91` |
| Alignment | `zipalign -c -P 16 4` OK |
| SHA-256 of APK 1.8.1 | `C9F3B8BB7295CAB775DA9AB9743DEF403D31994AB34EE3003A675E130B5DA4A6` |
| Permissions | identical to 1.6/1.7/1.8 (7 permissions of which 1 is signature-defined); no network permission |
| Manifest | identical (`allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules`, `BootReceiver`/`SpeedService` `exported=false`, `MainActivity exported=true`, signature-level `INTERNAL_STATE`, `HIDE_OVERLAY_WINDOWS`), 0 providers, non-debuggable |
| Anti-tapjacking | 12 `filterTouchesWhenObscured="true"` attributes unchanged in `activity_main.xml`; `setHideOverlayWindows(true)` API 31+ unchanged |
| Offensive reconnaissance | 42 entries in the APK, a single `classes.dex` of 45,640 bytes (568 strings extracted): **0 secret, URL, token, key or embedded certificate**; no native library, no Robolectric/JUnit/AndroidX Test/WebView class in the archive; no `keystore`/`.jks`/R8 mapping (only `META-INF/.../app-metadata.properties`); `aapt_rules.txt` retains `CheckableCardLayout` and `SpeedGraphView` for XML inflation |
| Test dependencies | `testImplementation("org.robolectric:robolectric:4.15.1")` + `android.useAndroidX=true` (test classpath only): **0 occurrences** of Robolectric, AndroidX Test or JUnit in the DEX or APK; the runtime APK remains AndroidX-free |
| Fingerprints | `dist/SHA256SUMS.txt` updated (APK 1.8.1 + certificate); `dist/DebitReseau-1.8.apk` replaced by `dist/DebitReseau-1.8.1.apk` |

Details of the 69 tests: **pure JUnit (52)** — `SpeedCalculatorTest` 12, `SpeedFormatterTest` 9,
`AppPrefsTest` 3, `SecurityHygieneTest` 3, `OverlayGeometryTest` 5, `OverlayDragStateTest` 5,
`GraphBufferTest` 7, `OverlayEnableFlowTest` 5, `BootStartPolicyTest` 3; **Robolectric (17)**
— `AppPrefsRobolectricTest` 4, `BootReceiverTest` 5, `CheckableCardLayoutTest` 4,
`NotificationFactoryTest` 4. Robolectric tests run under `@Config(sdk = [35])` and cover the real
SharedPreferences (legacy key `"enabled"`), the boot receiver, the accessible card and the
notification (v3 channel, texts, actions, immutable intents, day/night colors from resources).
Test API deprecation warnings were removed with `@Suppress("DEPRECATION")`; test compilation is
clean.

### 8.11 Verification of version 1.9.0 (branding release — Pouls)

Version 1.9.0 is a **display-name-only release**: the launcher label, notification title,
floating-pill window title, in-app header/subtitle/footer and showcase site adopt **Pouls** and
the tagline “Le pouls de votre réseau” (“The pulse of your network”). The package
`fr.debitreseau.indicateur`, namespace, theme name, preferences file, notification channel IDs,
`INTERNAL_STATE` permission, manifest, permissions, release signing key/certificate and test
suite are unchanged. **No new component, permission, dependency, network access or other attack
surface; no functional or security-model change.**

| Verification | Result |
|---|---|
| Unit tests (`testDebugUnitTest`) | **69 tests, 0 failures** (52 pure JUnit + 17 Robolectric), same suite as 1.8.1 |
| Lint (`lintDebug`, `lintVitalRelease`) | **0 errors**; 9 non-blocking warnings, unchanged (same IDs: `NestedWeights` ×4, `MonochromeLauncherIcon` ×2, `InternalInsetResource`, `InflateParams`, `DiscouragedApi`) |
| Release APK | **76,457 bytes**; `versionCode=11`, `versionName=1.9.0`, `minSdk=26`, `targetSdk=36`, non-debuggable, launcher label `Pouls` |
| Signature | v2 = **true**, v3 = **true**, v1 = false; certificate unchanged `cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91`; subject `CN=Debit Reseau, OU=Sideload, O=Debit Reseau, L=Personnel, C=FR` (historical identifiers kept unchanged) |
| Alignment | `zipalign -c -P 16 4` OK |
| SHA-256 of APK 1.9.0 | `F45AB3B951A26C18F88B2E2F6DEBBB50EA5F21B0F6A648D245406367573F9C45` |
| Permissions | identical to 1.8.1 (7 permissions of which 1 is signature-defined: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SYSTEM_ALERT_WINDOW`, `HIDE_OVERLAY_WINDOWS`, `INTERNAL_STATE`); no network permission |
| Manifest | identical (`allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules`, `BootReceiver`/`SpeedService` `exported=false`, `MainActivity exported=true`, signature-level `INTERNAL_STATE`, `HIDE_OVERLAY_WINDOWS`), 0 providers, non-debuggable |
| Anti-tapjacking | 12 `filterTouchesWhenObscured="true"` attributes unchanged in `activity_main.xml`; `setHideOverlayWindows(true)` API 31+ unchanged |
| Offensive reconnaissance | 42 entries, a single `classes.dex` of 45,632 bytes (568 extracted strings): **0 secret, URL, token, key or embedded certificate**; contains “Pouls” and no former brand string; no native library, no Robolectric/JUnit/AndroidX Test/WebView class in the archive; no `keystore`/`.jks`/R8 mapping (only `META-INF/.../app-metadata.properties`); `aapt_rules.txt` retains `CheckableCardLayout` and `SpeedGraphView` for XML inflation |
| Test dependencies | unchanged from 1.8.1 (`testImplementation` only); **0 occurrences** of Robolectric, AndroidX Test or JUnit in the DEX or APK |
| Distribution | `dist/Pouls-1.9.0.apk` and `docs/download/Pouls-1.9.0.apk`; old 1.8.1 APK removed from both; `dist/SHA256SUMS.txt` and `docs/download/SHA256SUMS.txt` updated (APK 1.9.0 + unchanged certificate) |
| Fingerprints | `dist/SHA256SUMS.txt` updated (APK 1.9.0 + certificate) |

**Conclusion**: 1.9.0 is a signed branding update, installable over 1.8.1 with the same key, with
no new attack surface, permission, component or dependency; **0 critical or high vulnerability**.

### 8.12 Verification of version 1.9.1 (review corrections)

Version 1.9.1 is a **maintenance release** that applies the review corrections to the
branding release: the full SHA-256 is displayed in both showcase heroes (so the clipboard
fallback can copy it), language-switch links use the canonical `fr/` and `../` URLs, French
glossary wording is aligned to “pastille flottante”, the floating-pill window title comes
from `R.string.app_name`, the footer version is built from the installed `versionName` via
`R.string.footer` (`Version %1$s`), `NotificationFactoryTest` asserts the literal “Pouls”,
`BrandingTest` guards brand/footer/manifest/overlay consistency, and `tools/check_showcase.py`
validates section parity, local links/assets, language switches and APK/checksum parity.
The package `fr.debitreseau.indicateur`, namespace, theme name, preferences file,
notification channel IDs, `INTERNAL_STATE` permission, manifest, 7 permissions, 12
`filterTouchesWhenObscured` attributes and release signing key/certificate are unchanged.
**No new component, permission, dependency, network access or other attack surface; no
change to the security model.**

| Verification | Result |
|---|---|
| Unit tests (`testDebugUnitTest`) | **70 tests, 0 failures** (52 pure JUnit + 18 Robolectric; new `BrandingTest` 1 Robolectric test) |
| Lint (`lintDebug`, `lintVitalRelease`) | **0 errors**; 9 non-blocking warnings, unchanged (same IDs: `NestedWeights` ×4, `MonochromeLauncherIcon` ×2, `InternalInsetResource`, `InflateParams`, `DiscouragedApi`) |
| Release APK | **76,793 bytes**; `versionCode=12`, `versionName=1.9.1`, `minSdk=26`, `targetSdk=36`, non-debuggable, launcher label `Pouls` |
| Signature | v2 = **true**, v3 = **true**, v1 = false; certificate unchanged `cb35d6b0df972b3a466c77f56b1598745803c9f7d85469223c7a1a9b5db87d91`; subject `CN=Debit Reseau, OU=Sideload, O=Debit Reseau, L=Personnel, C=FR` (historical identifiers kept unchanged) |
| Alignment | `zipalign -c -P 16 4` OK |
| SHA-256 of APK 1.9.1 | `8826DBE79B095B087DFC2449A3E894C262A5B9EB22BA99763D4AFF15A97D0684` |
| Permissions | identical to 1.9.0 (7 permissions of which 1 is signature-defined: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SYSTEM_ALERT_WINDOW`, `HIDE_OVERLAY_WINDOWS`, `INTERNAL_STATE`); no network permission |
| Manifest | identical (`allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules`, `BootReceiver`/`SpeedService` `exported=false`, `MainActivity exported=true`, signature-level `INTERNAL_STATE`, `HIDE_OVERLAY_WINDOWS`), 0 providers, non-debuggable |
| Anti-tapjacking | 12 `filterTouchesWhenObscured="true"` attributes unchanged in `activity_main.xml`; `setHideOverlayWindows(true)` API 31+ unchanged |
| Offensive reconnaissance | 42 entries, a single `classes.dex` of 46,320 bytes (576 extracted ASCII strings): **0 secret, URL, token, key or embedded certificate**; no former brand string and no literal “Pouls” in the DEX — the overlay title now resolves `R.string.app_name`, while the resource table contains “Pouls” and `Version %1$s`; no native library, no Robolectric/JUnit/AndroidX Test/WebView class in the archive; no `keystore`/`.jks`/R8 mapping (only `META-INF/.../app-metadata.properties`); `aapt_rules.txt` retains `CheckableCardLayout` and `SpeedGraphView` for XML inflation; 9 base64-like regex hits reviewed as class descriptors, not secrets |
| Test dependencies | unchanged from 1.8.1 (`testImplementation` only); **0 occurrences** of Robolectric, AndroidX Test or JUnit in the DEX or APK |
| Showcase checker | `python tools\check_showcase.py` → `SHOWCASE_OK`: 16 shared section ids, local links/assets, canonical language switches and APK/checksum consistency verified; EN/FR iframe layout checked from 280 to 1440 px with no horizontal overflow |
| Distribution | `dist/Pouls-1.9.1.apk` and `docs/download/Pouls-1.9.1.apk`; 1.9.0 APK removed from both local distribution folders (remote 1.9.0 release unchanged); `dist/SHA256SUMS.txt` and `docs/download/SHA256SUMS.txt` updated (APK 1.9.1 + unchanged certificate); showcase screenshots regenerated with 1.9.1 version strings |
| Fingerprints | `dist/SHA256SUMS.txt` updated (APK 1.9.1 + certificate) |

**Conclusion**: 1.9.1 is a signed maintenance update, installable over 1.9.0 with the same
key, with no new attack surface, permission, component or dependency; **0 critical or high
vulnerability**.

## Appendix A — Files modified by the fixes (1.2 → 1.3)

| File | Change |
|---|---|
| `app/src/main/AndroidManifest.xml` | `allowBackup=false`, `fullBackupContent=false`, `dataExtractionRules`; signature permission `INTERNAL_STATE` + `uses-permission`; `BootReceiver exported=false` |
| `app/src/main/res/xml/data_extraction_rules.xml` | **New**: cloud and device transfer exclusions |
| `app/src/main/java/.../SpeedService.kt` | `PERMISSION_INTERNAL_STATE` constant; `sendBroadcast(..., PERMISSION_INTERNAL_STATE)` |
| `app/src/main/java/.../MainActivity.kt` | `registerReceiver(..., PERMISSION_INTERNAL_STATE, null)` on API < 33 |
| `app/build.gradle.kts` | Version 1.3 (code 4); dedicated `release` signing configuration loaded from `keystore.properties`; guard when secrets are missing |
| `keystore/release.jks`, `keystore.properties` | **New** (outside the repository, `.gitignore`): RSA 4096 key and signing secrets |
| `.gitignore` | Added `keystore.properties` and `keystore/` |
| `app/src/main/res/values/strings.xml` | Footer “Version 1.3” |
| `SECURITY_AUDIT.md` | **New**: this report |
| `README.md` | 1.3 update (APK, signature, security, installation) |

### Additional hardening (1.3 → 1.4)

| File | Change |
|---|---|
| `app/src/main/AndroidManifest.xml` | Added the normal permission `HIDE_OVERLAY_WINDOWS` (required by `Window.setHideOverlayWindows`, anti-tapjacking) |
| `app/src/main/java/.../SpeedService.kt` | Channel `debit_reseau_indicateur_v3`; `lockscreenVisibility = VISIBILITY_PRIVATE`; `.setVisibility(VISIBILITY_PRIVATE)`; removal of the old `v1` and `v2` channels |
| `app/src/main/java/.../MainActivity.kt` | `window.setHideOverlayWindows(true)` on API 31+ (hides third-party overlays and the pill above the application screen) |
| `app/build.gradle.kts` | Version 1.4 (code 5); `compileSdk = 36`, `targetSdk = 36` |
| `app/src/main/res/values/strings.xml` | Footer “Version 1.4” |
| `dist/SHA256SUMS.txt` | **New**: APK + certificate fingerprints, subject, verification command |
| `Documents\DebitReseau-keystore-backup-2026-12-20.tar.enc` | **New** (outside the project): AES-256 encrypted backup of the signing key (R1) |
| `SECURITY_AUDIT.md`, `README.md` | 1.4 update (residual risk treatment, verification, instructions) |

### Aggressive pentest (1.4 → 1.5)

| File | Change |
|---|---|
| `app/src/main/res/layout/activity_main.xml` | `android:filterTouchesWhenObscured="true"` on the root and the 10 interactive controls (anti-tapjacking API 26–30) |
| `app/src/main/java/.../SpeedService.kt` | `overlayVerticalBounds()`: confinement of the pill between status bar/notch and navigation bar (placement, drag, saved position, rotation) |
| `app/build.gradle.kts` | Version 1.5 (code 6); `enableV2Signing = true`, `enableV3Signing = true` |
| `app/src/main/res/values/strings.xml` | Footer “Version 1.5” |
| `tools/pentest-adb.ps1` | **New**: automated ADB pentest campaign (T01–T09, report `tools/pentest-results.txt`) |
| `dist/SHA256SUMS.txt` | Fingerprints updated (APK 1.5) |
| `SECURITY_AUDIT.md`, `README.md` | Section 8 (aggressive pentest, severities, 1.5 fixes) |

### Visual improvements and optimization (1.5 → 1.6)

| File | Change |
|---|---|
| `app/src/main/java/.../SpeedGraphView.kt` | Smoothed cubic curves, 25/50/75% guide lines, baseline, head points with halo, horizontal margin, damped scale (immediate rise, 8%/sample decay), no allocation in `onDraw()` |
| `app/src/main/res/layout/activity_main.xml` | Colored arrow tiles in the preview, `fontFeatureSettings="tnum"` on large figures, *ripple* on tappable cards, « RÉGLAGES » (“SETTINGS”) section title, 72 dp graph, badge at 11 sp; the 11 `filterTouchesWhenObscured` attributes are kept |
| `app/src/main/res/layout/overlay_speed.xml`, `drawable/bg_overlay.xml` | Vertical gradient, vertical separator between download and upload, `tnum` figures, refined margins |
| `app/src/main/res/layout/notification_speed*.xml` | `tnum` figures (stable width in the shade) |
| `app/src/main/res/values/themes.xml` | Rounded *ripple* on segments (`SegmentPill`) |
| `app/src/main/res/values/colors.xml` | Removed `card` (unused); `overlay_bg_top` + `overlay_bg` used by the gradient |
| `app/src/main/res/drawable/` | **New**: `bg_arrow_tile_down.xml`, `bg_arrow_tile_up.xml`, `ripple_card.xml`, `ripple_segment.xml` |
| `app/src/main/java/.../SpeedService.kt` | `PendingIntent` (content, stop, repost) and the « Arrêter » (“Stop”) action cached; drag bounds computed on `ACTION_DOWN`; `setTextIfChanged()`; clamped float conversion to prevent overflow |
| `app/src/main/java/.../MainActivity.kt` | `setTextIfChanged()` for the preview and legends |
| `app/src/main/res/values/strings.xml` | Labels « Descendant » / « Montant » (“Download” / “Upload”) (arrow tiles), « RÉGLAGES » (“SETTINGS”), footer “Version 1.6” |
| `app/build.gradle.kts` | Version 1.6 (code 7) |
| `dist/SHA256SUMS.txt` | Fingerprints updated (APK 1.6) |
| `SECURITY_AUDIT.md`, `README.md` | Section 8.7, Appendix A, changelog and 1.6 verification |

### Pastel redesign, mosaic icon and opening effects (1.6 → 1.7)

| File | Change |
|---|---|
| `app/src/main/res/values/colors.xml` | “Soft slate” palette and pastel accents (background `#2A334A`, sky `#9BDEF6`, peach `#FFB9A2`, mint `#A8E6CF`, lavender `#C6B5FF`, etc.); text contrast ≥ 4.5:1 |
| `app/src/main/res/drawable/bg_screen.xml` | Slate halo and pastel lavender glow |
| `app/src/main/res/drawable/bg_card.xml`, `bg_dot.xml`, `bg_arrow_tile_down.xml`, `bg_arrow_tile_up.xml` | Colors from the new palette |
| `app/src/main/res/drawable/ic_launcher_background.xml` | **Replaced**: 15×15 mosaic of 225 pastel cubes (41 shades, slate joints) |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | **Replaced**: 22 beveled cubes forming a sky-blue ↓ and a peach ↑ |
| `app/src/main/res/drawable/ic_launcher_monochrome.xml` | **New**: white silhouette of the 22 cubes for Android 13+ themed icons |
| `app/src/main/res/mipmap-anydpi-v33/ic_launcher.xml`, `ic_launcher_round.xml` | `<monochrome>` points to `@drawable/ic_launcher_monochrome` |
| `app/src/main/res/layout/activity_main.xml` | Added `android:id="@+id/live_dot"` on the badge dot; 11 `filterTouchesWhenObscured` attributes kept |
| `app/src/main/java/.../MainActivity.kt` | Opening effects (fade + zoom, staggered reveal of the 9 sections), mint dot pulse, respect for `areAnimatorsEnabled()`, cancellation/final state in `onPause()`, `speedGraph.playReveal()` call in `startPreview()` |
| `app/src/main/java/.../SpeedGraphView.kt` | Left → right reveal of the trace (650 ms, `clipRect`, no allocation in `onDraw()`), cancelled in `onDetachedFromWindow()` |
| `app/src/main/java/.../SpeedService.kt` | Night/day variants of notification colors matched to the pastel palette |
| `app/src/main/res/values/strings.xml` | Footer “Version 1.7” |
| `app/build.gradle.kts` | Version 1.7 (code 8) |
| `dist/SHA256SUMS.txt` | Fingerprints updated (APK 1.7) |
| `SECURITY_AUDIT.md`, `README.md` | Section 8.8, Appendix A, changelog, icon, opening effects and 1.7 verification |

### Ergonomics and accessibility (1.7 → 1.8)

| File | Change |
|---|---|
| `app/src/main/java/.../CheckableCardLayout.kt` | **New**: toggle card (`LinearLayout` + `Checkable`) exposing *switch* role, checked state, `stateDescription` « Activé »/« Désactivé » (“Enabled”/“Disabled”, API 30+), `toggle()` via `performClick()`, click and anti-tapjacking filters kept |
| `app/src/main/java/.../MainActivity.kt` | Bindings for the `row_enable`/`row_overlay`/`row_autostart` cards, `isChecked` synchronization, header badge driven by the actual state, pulse conditioned on active state and `resumed`, persistent permission/notification status, « Mesure… » (“Measuring…”) before the first reading, spoken descriptions for segments, side margin read from `dimens`, collapsible notes |
| `app/src/main/res/layout/activity_main.xml` | « Notification de débit » (“Data rate notification”) card first, dynamic badge, « Avancé » (“Advanced”) block (`row_autostart`), collapsible notes (`notes_toggle`/`notes_body`), 3 `CheckableCardLayout`; 12 `filterTouchesWhenObscured="true"` |
| `app/src/main/res/values/dimens.xml` | **New**: spacing, radii, touch targets (48 dp), icon/arrow sizes and `text_micro` 12 sp tokens |
| `app/src/main/res/values-sw600dp/dimens.xml` | **New**: `content_padding_h` 80 dp for tablets and foldables |
| `app/src/main/res/values/themes.xml` | `SegmentPill`: `wrap_content`, minimum height 48 dp, padding via tokens, removal of `singleLine` |
| `app/src/main/res/values/strings.xml` | 1.8 labels (active/stopped badges, permission statuses, segment descriptions, « Mesure… » (“Measuring…”), titles/notes, a11y states); footer “Version 1.8” |
| `app/src/main/res/drawable/` | Radii and sizes of existing backgrounds (`bg_card`, `ripple_card`, `bg_pill`, `bg_segment*`, `ripple_segment`, `bg_icon_tile`, `bg_overlay`) expressed via `dimens` tokens; no color changed |
| `app/build.gradle.kts` | Version 1.8 (code 9) |
| `dist/SHA256SUMS.txt` | Fingerprints updated (APK 1.8) |
| `SECURITY_AUDIT.md`, `README.md` | Section 8.9, Appendix A, changelog, screen, ergonomics/accessibility and 1.8 verification |

### Internal refactoring — wave 2 (1.8 → 1.8.1)

| File | Change |
|---|---|
| `app/src/main/java/.../NotificationFactory.kt` | **New**: v3 channel (removal of the legacy `v1`/`v2` channels) and notification building; immutable/cached `PendingIntent`s; colors read from resources |
| `app/src/main/java/.../IndicatorController.kt` | **New**: `start`/`stop`/`refreshIfRunning` façade + pure `BootStartPolicy` (start, update, auto-restart) |
| `app/src/main/java/.../OverlayEnableFlow.kt` | **New**: state machine `IDLE` / `AWAITING_OVERLAY_PERMISSION` / `AWAITING_NOTIFICATION_PERMISSION` |
| `app/src/main/java/.../OverlayGeometry.kt` | **New**: pure pill geometry + `OverlayDragState` (touch threshold, clamping, dragging) |
| `app/src/main/java/.../GraphBuffer.kt` | **New**: 40-point ring buffer + scale (12% margin, 8% decay) |
| `app/src/main/java/.../PreviewController.kt` | **New**: preview sampling and texts (dedicated handler, delayed first reading) |
| `app/src/main/java/.../MainActivity.kt` | Uses `PreviewController`, `OverlayEnableFlow`, `IndicatorController`, `bindCheckableCard`; fixes the double start after notification permission; `indicatorRequested` |
| `app/src/main/java/.../SpeedService.kt` | Uses `NotificationFactory` and `OverlayGeometry`/`OverlayDragState`; `dispatchAction`; `indicatorRequested` |
| `app/src/main/java/.../SpeedGraphView.kt` | Uses `GraphBuffer` |
| `app/src/main/java/.../BootReceiver.kt` | Uses `BootStartPolicy` and `IndicatorController` |
| `app/src/main/java/.../AppPrefs.kt` | `enabled` → `indicatorRequested`, legacy key `"enabled"` kept |
| `app/src/main/res/values/colors.xml`, `values-night/colors.xml` | Notification colors in resources (day/night) |
| `app/src/main/res/values/strings.xml` | Footer “Version 1.8.1” |
| `app/build.gradle.kts`, `gradle.properties` | Robolectric 4.15.1 in `testImplementation` + `android.useAndroidX=true` (test classpath only); version 1.8.1 (code 10) |
| `app/src/test/java/...` | 9 new test files (JUnit and Robolectric); 69 tests total |
| `dist/DebitReseau-1.8.1.apk`, `dist/SHA256SUMS.txt` | 1.8.1 APK and updated fingerprints (`DebitReseau-1.8.apk` removed) |
| `tools/pentest-adb.ps1` | Expected version 1.8.1 |
| `SECURITY_AUDIT.md`, `README.md` | Section 8.10, Appendix A, changelog, file tree, tests and 1.8.1 verification |

### Branding release — Pouls (1.8.1 → 1.9.0)

| File | Change |
|---|---|
| `app/src/main/res/values/strings.xml` | Display name `app_name` and notification title `notif_title` → “Pouls”; subtitle “Le pouls de votre réseau” (“The pulse of your network”); footer “Version 1.9.0”; no other UI string changed |
| `app/src/main/java/.../SpeedService.kt` | Floating-pill overlay window title → “Pouls” (window title only) |
| `app/build.gradle.kts` | Version 1.9.0 (code 11); no dependency change |
| `dist/Pouls-1.9.0.apk`, `docs/download/Pouls-1.9.0.apk` | New signed release APK (76,457 bytes, SHA-256 `F45AB3B951A26C18F88B2E2F6DEBBB50EA5F21B0F6A648D245406367573F9C45`); 1.8.1 APK removed |
| `dist/SHA256SUMS.txt`, `docs/download/SHA256SUMS.txt` | Fingerprints updated (APK 1.9.0 + unchanged certificate and backup record) |
| `docs/index.html`, `docs/fr/index.html`, `docs/assets/site.css`, `docs/assets/site.js` | Showcase site renamed to Pouls and localized (English default + French page, language switch keeping the current section, updated links, mockups and downloads) |
| `docs/screenshots/` | Regenerated mockups with the Pouls brand and 1.9.0 strings |
| `tools/pentest-adb.ps1` | Expected version 1.9.0 and Pouls display name in comments/report header; package and ADB commands unchanged |
| `README.md`, `SECURITY_AUDIT.md` | 1.9.0 branding, repository rename (`Emellane/pouls`), section 8.11, appendices, changelog and verification tables |

### Review corrections (1.9.0 → 1.9.1)

| File | Change |
|---|---|
| `app/build.gradle.kts` | Version 1.9.1 (code 12); no dependency change |
| `app/src/main/java/.../SpeedService.kt` | Floating-pill overlay window title uses `getString(R.string.app_name)` instead of the literal “Pouls” (window title only) |
| `app/src/main/java/.../MainActivity.kt`, `app/src/main/res/layout/activity_main.xml` | `footer` TextView identified and filled from `PackageManager` `versionName` via `R.string.footer` |
| `app/src/main/res/values/strings.xml` | Footer template `Sans publicité · Sans accès Internet · Version %1$s` (version supplied at runtime); no other UI string changed |
| `app/src/test/java/.../NotificationFactoryTest.kt` | Asserts literal notification title “Pouls” |
| `app/src/test/java/.../BrandingTest.kt` | **New**: 1 Robolectric test checking brand strings, dynamic footer/version consistency, manifest label and overlay title source |
| `docs/index.html`, `docs/fr/index.html` | 1.9.1 current version, APK links, size, full SHA-256 in both heroes, canonical language-switch URLs, aligned FR terminology, new 1.9.1 changelog entry, 70-test stat; historical 1.9.0 entry preserved |
| `docs/screenshots/app-main.png`, `docs/screenshots/design-preview.png` | Regenerated mockups with version 1.9.1 |
| `dist/Pouls-1.9.1.apk`, `docs/download/Pouls-1.9.1.apk` | New signed release APK (76,793 bytes, SHA-256 `8826DBE79B095B087DFC2449A3E894C262A5B9EB22BA99763D4AFF15A97D0684`); 1.9.0 APK removed from both local distribution folders |
| `dist/SHA256SUMS.txt`, `docs/download/SHA256SUMS.txt` | Fingerprints updated (APK 1.9.1 + unchanged certificate and backup record) |
| `tools/pentest-adb.ps1` | Expected version 1.9.1 |
| `tools/check_showcase.py` | **New**: standard-library checker for shared section ids, local links/assets, canonical language switches and APK/SHA-256 parity |
| `README.md`, `SECURITY_AUDIT.md` | 1.9.1 documentation, section 8.12, appendices, changelog and verification tables |

## Appendix B — Reproducible static analysis commands

```powershell
$bt = "$env:ANDROID_HOME\build-tools\36.0.0"
$az = "$env:ANDROID_HOME\cmdline-tools\latest\bin\apkanalyzer.bat"
$apk = "dist\Pouls-1.9.1.apk"

& "$bt\aapt2.exe" dump badging $apk
& "$bt\aapt2.exe" dump permissions $apk
& "$bt\aapt2.exe" dump xmltree $apk --file AndroidManifest.xml | Select-String "allowBackup|fullBackupContent|dataExtractionRules|debuggable"
& "$bt\apksigner.bat" verify --verbose --print-certs $apk
& "$bt\zipalign.exe" -c -P 16 4 $apk
& $az manifest print $apk
Get-FileHash $apk -Algorithm SHA256
```

## Appendix C — Dynamic test campaign (to be run with ADB access)

Prerequisite: `adb connect <ip>:<port>` (paired wireless debugging) or USB. Each test states the
**expected** (secure) result.

**Automation**: `powershell -ExecutionPolicy Bypass -File tools\pentest-adb.ps1` (option
`-Serial <ip>:<port>`) runs tests T01–T09 — the dynamic equivalent of D1–D5, D7–D9, D12 and
D14 — and writes its report to `tools\pentest-results.txt`. Version 1.9.1 must be installed and
the indicator enabled for T07/T09.

| # | Test | Command | Expected |
|---|---|---|---|
| D1 | Starting the service from a third-party app / the shell | `adb shell am start-foreground-service -n fr.debitreseau.indicateur/.SpeedService -a fr.debitreseau.indicateur.action.START` | Denied: `SecurityException` / “not exported” |
| D2 | Stopping the service from the shell | `adb shell am stopservice -n fr.debitreseau.indicateur/.SpeedService` | Denied (service not exported) |
| D3 | Explicit targeting of the boot receiver | `adb shell am broadcast -n fr.debitreseau.indicateur/.BootReceiver -a android.intent.action.BOOT_COMPLETED` | Denied: receiver not exported / protected broadcast |
| D4 | Spoofing the internal state broadcast (API < 33) | `adb shell am broadcast -p fr.debitreseau.indicateur -a fr.debitreseau.indicateur.action.STATE_CHANGED` | Not received (signature permission required) |
| D5 | Reading the application data | `adb shell run-as fr.debitreseau.indicateur cat shared_prefs/debit_reseau_prefs.xml` | Denied (`run-as`: APK not debuggable) |
| D6 | ADB backup | `adb backup -f backup.ab fr.debitreseau.indicateur` | No data (backup disabled); the file does not contain the application |
| D7 | Attributes of the installed package | `adb shell dumpsys package fr.debitreseau.indicateur \| Select-String "versionName\|versionCode\|flags=\|legacyNativeLibraryDir"` | `versionName=1.9.1`, `versionCode=12`, no `DEBUGGABLE` |
| D8 | Effective permissions | `adb shell dumpsys package fr.debitreseau.indicateur \| Select-String "granted=true"` | Only the listed permissions (including `SYSTEM_ALERT_WINDOW` only if enabled by the user) |
| D9 | Reboot | Reboot the phone then `adb shell dumpsys activity services fr.debitreseau.indicateur \| Select-String isForeground` | Service restarted if the indicator was active (validates `BootReceiver exported=false`) |
| D10 | Persistence after update | `adb install -r dist\Pouls-1.9.1.apk` (after uninstalling any debug version 1.0–1.2) | Installation OK with the dedicated key; then try `adb install -r` of a later version (1.9.2+) signed with the same key: accepted without uninstalling |
| D11 | No residual HTTP server | `Get-Process python -ErrorAction SilentlyContinue` / `Test-NetConnection 192.0.2.11 -Port 8765` | No active installation server |
| D12 | Notification visibility | `adb shell dumpsys notification --noredact \| Select-String "debit_reseau_indicateur\|vis=\|mVisibility"` | Channel `debit_reseau_indicateur_v3`; notification `vis=PRIVATE` (content hidden on the lock screen); old `v1`/`v2` channels marked deleted (`mDeleted=true`) |
| D13 | Anti-tapjacking | Open the application screen with a third-party pill displayed, then `adb shell dumpsys window windows \| Select-String "HIDE_NON_SYSTEM_OVERLAY\|fr.debitreseau"` | The `MainActivity` window carries the non-system overlay hiding flag; third-party overlays (and the pill) do not cover the application screen |
| D14 | Lock screen (visual) | Lock the phone then `adb exec-out screencap -p > lock.png` | The « Pouls » notification does not show the figures on the lock screen; they reappear after unlocking |

## Appendix D — Glossary

- **Overlay**: a window drawn on top of other applications (`TYPE_APPLICATION_OVERLAY`).
- **Signature permission**: a permission granted only to applications signed with the
  certificate declaring the permission.
- **`RECEIVER_NOT_EXPORTED`**: Android 13+ flag preventing other applications from sending
  broadcasts to a dynamically registered receiver.
- **Tapjacking**: tricking the user into touching an element covered by a malicious window.
- **Keystore**: a password-protected container holding the private signing key.

*Report written as part of a defensive audit of the user's personal application; no third-party
system was tested or targeted.*
