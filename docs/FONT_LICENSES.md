# Bundled fonts and licences

Settings → Appearance offers eleven selectable typefaces plus a **System default** option that
leaves the platform font untouched. Every bundled family is licensed under the **SIL Open Font
License 1.1**, which permits redistribution with the copyright notice and the full licence text.
The full SIL Open Font License 1.1 texts ship with the app in
`app/src/main/assets/font-licenses/`.

- Font binaries: `app/src/main/res/font/` (static Regular 400 and Bold 700 TTF per family).
- Verbatim licence texts: `app/src/main/assets/font-licenses/<google-fonts-directory>-OFL.txt`.
- Stable preference key: `app_font` (`default` means the platform font); see
  `ui/theme/AppFont.kt` and `data/preferences/UserPreferencesRepository.kt`.

## Families and sources

All sources are the official [`google/fonts`](https://github.com/google/fonts) `main` tree.
Variable masters were pinned to static Regular/Bold instances locally with `fontTools`
(`varLib.instancer`, weights 400 and 700, all other axes left at their defaults). Lato and Poppins
already ship static TTFs in that tree and are copied verbatim. No family is bundled without its
OFL text.

| Family | Display name | Bundled files | Source master(s) | Licence |
| --- | --- | --- | --- | --- |
| JetBrains Mono | JetBrains Mono | `jetbrains_mono_regular.ttf`, `jetbrains_mono_bold.ttf` | [`JetBrainsMono[wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/jetbrainsmono/JetBrainsMono%5Bwght%5D.ttf) | [`jetbrainsmono-OFL.txt`](../app/src/main/assets/font-licenses/jetbrainsmono-OFL.txt) |
| Inter | Inter | `inter_regular.ttf`, `inter_bold.ttf` | [`Inter[opsz,wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/inter/Inter%5Bopsz%2Cwght%5D.ttf) | [`inter-OFL.txt`](../app/src/main/assets/font-licenses/inter-OFL.txt) |
| Lato | Lato | `lato_regular.ttf`, `lato_bold.ttf` | [`Lato-Regular.ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/lato/Lato-Regular.ttf), [`Lato-Bold.ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/lato/Lato-Bold.ttf) | [`lato-OFL.txt`](../app/src/main/assets/font-licenses/lato-OFL.txt) |
| Open Sans | Open Sans | `open_sans_regular.ttf`, `open_sans_bold.ttf` | [`OpenSans[wdth,wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/opensans/OpenSans%5Bwdth%2Cwght%5D.ttf) | [`opensans-OFL.txt`](../app/src/main/assets/font-licenses/opensans-OFL.txt) |
| Montserrat | Montserrat | `montserrat_regular.ttf`, `montserrat_bold.ttf` | [`Montserrat[wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/montserrat/Montserrat%5Bwght%5D.ttf) | [`montserrat-OFL.txt`](../app/src/main/assets/font-licenses/montserrat-OFL.txt) |
| Poppins | Poppins | `poppins_regular.ttf`, `poppins_bold.ttf` | [`Poppins-Regular.ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Regular.ttf), [`Poppins-Bold.ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Bold.ttf) | [`poppins-OFL.txt`](../app/src/main/assets/font-licenses/poppins-OFL.txt) |
| Nunito Sans | Nunito Sans | `nunito_sans_regular.ttf`, `nunito_sans_bold.ttf` | [`NunitoSans[YTLC,opsz,wdth,wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/nunitosans/NunitoSans%5BYTLC%2Copsz%2Cwdth%2Cwght%5D.ttf) | [`nunitosans-OFL.txt`](../app/src/main/assets/font-licenses/nunitosans-OFL.txt) |
| Source Sans 3 | Source Sans 3 | `source_sans_3_regular.ttf`, `source_sans_3_bold.ttf` | [`SourceSans3[wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/sourcesans3/SourceSans3%5Bwght%5D.ttf) | [`sourcesans3-OFL.txt`](../app/src/main/assets/font-licenses/sourcesans3-OFL.txt) |
| Work Sans | Work Sans | `work_sans_regular.ttf`, `work_sans_bold.ttf` | [`WorkSans[wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/worksans/WorkSans%5Bwght%5D.ttf) | [`worksans-OFL.txt`](../app/src/main/assets/font-licenses/worksans-OFL.txt) |
| Playfair Display | Playfair Display | `playfair_display_regular.ttf`, `playfair_display_bold.ttf` | [`PlayfairDisplay[wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/playfairdisplay/PlayfairDisplay%5Bwght%5D.ttf) | [`playfairdisplay-OFL.txt`](../app/src/main/assets/font-licenses/playfairdisplay-OFL.txt) |
| Fira Code | Fira Code | `fira_code_regular.ttf`, `fira_code_bold.ttf` | [`FiraCode[wght].ttf`](https://raw.githubusercontent.com/google/fonts/main/ofl/firacode/FiraCode%5Bwght%5D.ttf) | [`firacode-OFL.txt`](../app/src/main/assets/font-licenses/firacode-OFL.txt) |

## Reserved Font Names

Three OFL texts reserve a name. Lato is bundled verbatim, so its internal name is unchanged. The
derived instances of the other two were renamed internally to avoid shipping a modified font under
a reserved name; the Settings UI still shows the brand name, which is plain UI text and not a font
name:

- Playfair Display → internal family `IronPulse Playfair` (RFN “Playfair Display”).
- Source Sans 3 → internal family `IronPulse Source Sans` (RFN “Source”).

## Verification performed

- Every TTF starts with the TrueType magic `00 01 00 00` and is well over 100 KB.
- Every file parses with `fontTools`, has `OS/2.usWeightClass` 400 or 700, and has the expected
  family in its `name` table.
- All eleven OFL files contain the full SIL Open Font License 1.1 text and the upstream copyright
  notice; they are shipped unmodified.

## Notes for maintainers

- Do not replace a bundled TTF with a variable master: variable-font axis settings are not reliable
  on the app's `minSdk = 24`. Keep two static weights per family.
- Family display names are brand names. They are intentionally not translated in the seven locale
  variants of `strings_settings.xml`; only the surrounding UI strings are localized.
- The specimen `Aa Bb Cc 123` is identical in all eight locale files on purpose — it is a Latin
  type specimen, not prose. `scripts/i18n/validate_resources.py` therefore reports seven expected
  `UNTRANSLATED_IDENTICAL` warnings for it (zero errors); all other font keys are localized.
