# 06 — Device baseline (read-only audit)

Collected 2026-11-29 (~23:08–23:10 UTC) by the delegated device-baseline agent
(`opencode-go/hy4-flash-free#high`). **No device or repo-source mutations were performed.**
No install, uninstall, clear-data, session-attach or session-create was executed.

Target device: physical **Poco X4 GT**, serial `DM9X8LFQYHSSQKIN`.

## Commands used

All AndroidForge commands used the 1.0.0 CLI at
`C:\Users\Ivan\Desktop\AndroidForge\Apps\AndroidForge 1.0.0\androidforge.exe` with `--json`:

| Command | Purpose |
|---|---|
| `androidforge --version --json` | CLI version |
| `androidforge devices list --json` | Connected devices overview |
| `androidforge devices inspect --json --serial DM9X8LFQYHSSQKIN` | Full device properties |
| `androidforge devices health --json --serial DM9X8LFQYHSSQKIN` | Battery/thermal/storage/network/screen health |
| `androidforge app status --json --serial DM9X8LFQYHSSQKIN com.aistudio.fitness.ironpulse` | Process/foreground/version state |
| `androidforge app info --json --serial DM9X8LFQYHSSQKIN com.aistudio.fitness.ironpulse` | Installed APK path, data dir, flags |
| `androidforge app list --json --serial DM9X8LFQYHSSQKIN --filter ironpulse` | Package presence |
| `androidforge doctor --json` | Host/SDK/tools/sessions/disk readiness |
| `androidforge session current --json` / `session list --json --brief` | Session ownership |
| `androidforge agent brief --dry-run --json` | Non-mutating agent snapshot |

Low-level read-only checks used the on-device `sha256sum`, `pm path`, `run-as … du -sh`
via `adb.exe` (platform-tools), plus local `apksigner verify --print-certs`,
`keytool -list -v`, `Get-FileHash` and `Get-PSDrive`.

## 1. Device identity and health

| Field | Value |
|---|---|
| Serial | `DM9X8LFQYHSSQKIN` |
| Kind / state | physical / `device` (ADB authorized) |
| Manufacturer / brand | Xiaomi / POCO |
| Model / marketing name | `22041216G` / POCO X4 GT |
| Product / device / codename | `xaga_eea` / `xaga` / `missi` |
| Build | `POCO/xaga_eea/xaga:14/UP1A.231005.007/OS2.0.2.0.ULOEUXM:user/release-keys` (HyperOS OS2.0.2.0.ULOEUXM, EEA/IT) |
| Android / API | 14 / 34 |
| ABI | `arm64-v8a` (also `armeabi-v7a`, `armeabi`) |
| SoC | MediaTek MT6895Z/TCZA (Dimensity 8100) |
| Resolution / density | 1080x2460 / 440 dpi |
| Boot | completed; uptime ~703,172 s (~8.1 d); bootloader locked, verified boot green; system `ro.debuggable=0` |
| Locale / timezone | system `it-IT`; `Europe/Rome` (useful baseline for i18n locale-switch tests) |
| Screen | on, interactive, unlocked |
| Battery | 81%, charging (USB), health good, 22.5 °C |
| Thermal | status `none` (code 0); CPU/GPU/NPU ~28.3 °C, skin ~24.7 °C, battery 22.5 °C |
| Memory | total 7.67 GiB, available ~3.00 GiB, swap 6 GiB (~4.4 GiB free) |
| Device storage | 114.33 GB total, 24.47 GB used (21.4%), **89.31 GB (~83.2 GiB) free** |
| Network | Wi-Fi on, mobile data active (`ccmni1`, WindTre IT), airplane mode off |

Verdict: **connected and healthy** — ample battery, cool thermals, plenty of free storage.

## 2. IronPulse installed state

| Field | Value |
|---|---|
| Package | `com.aistudio.fitness.ironpulse` (installed: yes) |
| versionName / versionCode | **5.1.3 / 18** |
| Base APK path | `/data/app/~~kJUXrQ-HThipKIEEm9Oe0Q==/com.aistudio.fitness.ironpulse-zY_eyl2RT77VyttoKWl0CA==/base.apk` |
| APK SHA-256 | `ccea95405048d89bed3347a9bcd3e24cea621e150878faf2eec9897d5177cd15` (device `sha256sum` == local `Get-FileHash` after pull) |
| App debuggable | **yes** (flags `DEBUGGABLE`, `HAS_CODE`, `ALLOW_CLEAR_USER_DATA`); `run-as` works |
| Data dir | `/data/user/0/com.aistudio.fitness.ironpulse` — **2.3 MB** (read-only `run-as … du -sh`) |
| Foreground / resumed | no / no |
| Process alive | no (`pidof`) |
| Task exists | yes (app is in recents/cached state) |
| Current foreground app | `com.calcsuite/.MainActivity` (CalcSuite) |
| Launcher activity | `com.aistudio.fitness.ironpulse/com.example.LauncherDefault` |
| POST_NOTIFICATIONS | determined, not granted |

The pulled APK is a temporary local copy at
`A:\ToolCache\tmp\opencode\ironpulse-installed-base.apk` (not part of the repo).

## 3. Signing certificate comparison

| Source | Certificate DN | SHA-256 fingerprint |
|---|---|---|
| Installed APK (`apksigner verify --print-certs`) | `C=US, O=Android, CN=Android Debug` | `0b6c65f2dabbadce1ab28e42687d64c8d49f33aaf29420af32979c8fc9cf683a` |
| Local `C:\Users\Ivan\.android\debug.keystore` (alias `androiddebugkey`, created 2026-11-25) | `C=US, O=Android, CN=Android Debug` | `f4e64544845e602ba4f52c4a34ed0efc18b381539daa2ea5ef0d84bdf397092c` |

**Mismatch.** Both are Android debug certificates with the same subject DN, but the public
fingerprints differ — the installed 5.1.3 build was signed with a *different* debug keystore
than the one currently on disk. No private key material was printed.

**Consequence:** Android will reject an in-place upgrade signed with the local keystore
(`INSTALL_FAILED_UPDATE_INCOMPATIBLE` / signature mismatch). A fresh install therefore requires
**uninstalling the current app first, which deletes its 2.3 MB of private data**. If any of that
data matters for the campaign, back it up first (the app is debuggable, so `app data export` /
`run-as` can do this before any uninstall). This task did not perform the backup or uninstall.

## 4. AndroidForge readiness and session state

- `doctor` overall: **success**; every check `ok` and **non-blocking** (host, CLI 1.0.0, project config
  IronPulse 0 errors/0 warnings, SDK, adb 1.0.41, emulator 37.3.10, aapt2, java 1.8.0_401,
  SDK licenses, artifacts `A:\...\Internal\.artifacts`, 1 AVD, WHPX virtualization, sessions, disk).
- Tools available: adb, emulator, aapt2, java, apksigner; **maestro** is listed available but its
  probe reports `ERROR: JAVA_HOME is set to an invalid directory: C:\Program Files (x86)\Common Files\Oracle\Java`.
  Doctor does not mark it blocking, but Maestro-driven `test` flows would need `JAVA_HOME`
  corrected first. AndroidForge `ui`, `capture` and `diagnostics` do not depend on Maestro.
- `agent brief --dry-run`: no session, no reachable device (expected: no session was acquired).
- `session current`: no pointer (`session_id: null`).
- `session list --brief`: the physical serial has **7 released/stale tombstones and 0 active sessions**.
  The only `ready` session in the whole store is `ses-38b8afc0aa22` (owner `SomniaAvdTesting`) on the
  **emulator-5554** device, which is a different device (Android 16 / x86_64).
- **No session was created or attached** in this audit. Read-only `devices`/`app` commands work without
  one. Later UI automation that requires a session should attach with an explicit owner and release it
  with that same owner, and must pass `--serial DM9X8LFQYHSSQKIN` because two devices are connected.

## 5. Disk space

| Location | Free | Used | Note |
|---|---|---|---|
| `C:` | **466.66 GB** (~434.6 GiB) | 532.38 GB | OS/user drive; enough for builds and APK backups |
| AndroidForge artifacts (`A:\...\Internal\.artifacts`) | **786 GB** | — | Doctor `disk` check ok |
| Device `/data` | **89.31 GB** (~83.2 GiB) | 24.47 GB (21.4%) | Plenty for install + test data |

No storage blocker for builds, APK backups or on-device test artifacts.

## 6. Risks and notes for the localization test campaign

1. **Signature mismatch (main risk):** fresh install from the local debug keystore requires an
   uninstall and loses the installed app's 2.3 MB data. Back up first or accept the loss. Record the
   newly installed APK's cert afterwards and confirm it becomes
   `f4e6…092c` (local keystore) before running tests.
2. **Two connected devices:** always pass `--serial DM9X8LFQYHSSQKIN`. `emulator-5554` is live and
   owned by another session; do not target it by accident.
3. **Maestro `JAVA_HOME` invalid:** fix `JAVA_HOME` if the campaign uses `androidforge test maestro`;
   otherwise use AndroidForge `ui`/`capture`/`diagnostics` for evidence.
4. **Locked user build:** system is `ro.debuggable=0` with locked bootloader, but IronPulse itself is
   debuggable so `run-as` based data export/inspection works. Do not rely on root.
5. **Locale baseline is Italian (`it-IT`, Europe/Rome):** start from a known locale (set explicitly
   per case) so the seven-language matrix is reproducible; do not assume English default.
6. Device is currently awake, unlocked and charging; app is not in the foreground. A later campaign
   should launch it explicitly and keep the screen awake during captures.

## Bottom line

- **Device ready: YES** — healthy, connected, authorized, well-provisioned, no session lock.
- **Current app:** `com.aistudio.fitness.ironpulse` **5.1.3 (18)**, debuggable; cert SHA-256
  `0b6c65f2…683a` (an old debug keystore).
- **Fresh install would wipe data: YES** — local debug keystore cert is `f4e64544…092c`, so an
  uninstall is mandatory before installing; the existing 2.3 MB of app data would be lost unless backed up.
- **AndroidForge readiness:** ready for read-only/UI automation; doctor all-green; only caveat is the
  Maestro `JAVA_HOME` probe error and the need to specify the serial.
- **Blockers:** none for the baseline audit or for installing a new build after an explicit
  uninstall + data-loss acknowledgement. Not a blocker but a required decision: whether to back up
  the current app data before that uninstall.
