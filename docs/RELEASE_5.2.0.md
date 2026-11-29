# IronPulse 5.2.0

## Overview

IronPulse is a local-first strength and calisthenics trainer for Android: no account, no tracking
and no server-side copy of your training data. Version 5.2.0 adds selectable app fonts, a fully
localized interface, localized exports and large-text accessibility layouts. Your workouts,
Routines, Schedules and backups are preserved by this update.

## What is new

### Selectable app fonts

Settings → Appearance offers eleven bundled typefaces plus **System default**, which leaves the
platform font untouched:

- JetBrains Mono
- Inter
- Lato
- Open Sans
- Montserrat
- Poppins
- Nunito Sans
- Source Sans 3
- Work Sans
- Playfair Display
- Fira Code

Each family ships static Regular and Bold weights under the SIL Open Font License 1.1. The choice
is saved between launches and applied throughout the app. Font sizes, weights and system text
scaling are unchanged, so accessibility text scaling still works. See
[FONT_LICENSES.md](FONT_LICENSES.md) for the family sources and licence details.

### Eight languages

The interface is available in English plus German, Spanish, French, Italian, Japanese, Brazilian
Portuguese and Simplified Chinese. This covers the 1,334-exercise library, Plan goals, the AI Coach,
Settings and the launcher widgets. Text you write yourself is not translated — see
[Known limitations](#known-limitations).

### Localized exports

PDF, CSV and Excel exports follow the selected app language. Table headings, instructions,
set/rep labels and effort targets use localized wording, and exercise names, goal labels, weekdays
and dates are resolved in the app language. Saved Routine and Schedule titles and descriptions stay
as authored. The document you preview is the document that is saved.

### Large text

At accessibility font scales of 1.5× and above, Home, Plan, the profile card, Settings and workout
controls reflow so long labels stay complete and controls remain reachable. Standard (1.0×)
layouts keep their familiar compact arrangement.

### GitHub support card

Settings → Support includes a localized card with a link to the public project repository.

## Upgrade and compatibility

| | |
|---|---|
| Version | 5.2.0 (versionCode 19) |
| Package | `com.aistudio.fitness.ironpulse` |
| Minimum Android | 7.1 (API 24) |
| Database | Room 20 |
| Backup format | `.ironpulse`, data schema 7 |
| Signing | The same production key as every public release |

- **Public 5.1.0 installs upgrade in place.** The package and signing certificate are unchanged,
  so Android keeps your database, history, routines, schedules and settings. Room 20 and backup
  data schema 7 are unchanged from 5.1.x; no data migration is required for public 5.1.x installs.
- Older public installs also upgrade in place: 5.0.x moves from Room 19 to Room 20 with the
  existing additive migration, and 4.4.0 installs follow the full migration chain.
- `.ironpulse` backups from earlier versions continue to import through the v1–v7 forward
  migration chain.
- **Internal debug builds through 5.1.3 (18) were debug-signed and never public.** If a device has
  one installed, uninstall it before installing a release-signed build. Public installs are not
  affected.

## Verification summary

- **1,043 JVM/Robolectric tests, 0 failures** (1 skipped).
- The interface was reviewed at standard (1.0×) and large (2.0×) accessibility font scales on a
  physical device: font picker, Plan goals, localized routine editing, the effort controls, the
  GitHub card and the reflowed layouts.
- PDF exports were checked in German, Japanese and Chinese; XLSX and CSV exports were checked with
  localized table content.
- The PDF table row-spacing change was revalidated: wrapped cells no longer collide with the row
  above or below them.
- Resource validation reported no errors.

## Download and verification

Download `IronPulse-5.2.0.apk` from the
[releases page](https://github.com/JuggyBob/IronPulse/releases/tag/v5.2.0), then compare its hash
with the published `.sha256` file before installing:

```bash
sha256sum IronPulse-5.2.0.apk
apksigner verify --print-certs IronPulse-5.2.0.apk
```

Public releases are signed with the certificate whose SHA-256 fingerprint is
`46893F8E6C463E01B7B849AEF18098331E4C162325E906D86762F16A6430BB2C`. A different signer is not an
IronPulse public release.

## Known limitations

- Custom and AI-authored text — routine and schedule titles, descriptions, custom goals and
  AI-created exercises — stays in its authored language by design; localization does not rewrite it.
- In Chinese and Japanese PDFs, text extraction can report Kangxi-radical codepoints instead of
  unified ideographs. The visible text and line wrapping are correct; this is a text-extraction
  artifact of the PDF.
- Some long German words wrap inside their table cells, for example within a table header. They
  remain inside their row; this is a column-width limitation of the existing table format.
- At 1.0× scale, the profile card can shorten a long metric label and the Plan routine editor keeps
  a compact one-line title. At 1.5× and above the labels and title are shown in full.
- AI features require a provider you configure yourself. Live provider calls were not part of this
  release's local verification.
- IronPulse is portrait-only; tablets and landscape layouts are not supported.

## More information

- [README](../README.md) — full feature guide, compatibility table and download history
- [CHANGELOG](../CHANGELOG.md) — complete 5.2.0 release notes and earlier history
- [SECURITY](../SECURITY.md) — supported versions, vulnerability reporting and build verification
- [FONT_LICENSES](FONT_LICENSES.md) — bundled font families and licences
