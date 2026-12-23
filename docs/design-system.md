Moved from CLAUDE.md on 2026-12-23.

## Design system

- Color: Material 3 tonal palette generated via the Material Theme Builder
  (warm amber/coral seed, not a generic blue/purple) — `dynamicColor` is
  explicitly set to `false` in `SocialClubTheme`, since Android 12+'s
  wallpaper-derived dynamic color would otherwise silently override the
  deliberate palette.
- Typography: two bundled Google Fonts (not downloadable-fonts/
  `fonts_certs.xml` — bundled `.ttf` files in `res/font/`, simpler and no
  Play Services runtime dependency): **Sora** (SemiBold/Bold only) for
  display/headline/title roles, **Manrope** for body/label roles. Applied
  via `baseline.someStyle.copy(fontFamily = ...)`, preserving Material 3's
  default sizes/spacing per role while only swapping the font.
- Shapes: `AppShapes` (Material 3 `Shapes`), plus a dedicated
  `TextFieldTopRoundedShape` (rounded top corners, square bottom) matching
  Material 3's actual filled-TextField spec — not just a uniform
  `RoundedCornerShape` applied blindly.
- Reusable components in `ui/components/`: `AppPrimaryButton` /
  `AppSecondaryButton` (with an `isLoading` spinner state),
  `AppTextField` (filled style, theme-driven colors, bundles its own error
  message), `AppAvatar` (photo-or-initials), `AppCard` (flat, zero
  elevation, tonal `surfaceContainer` background — matches a soft, flat
  reference aesthetic, not Material's default drop-shadow card), and
  semantic text wrappers `TitleText` / `SubtitleText` / `BodyText` /
  `CaptionText` / `LabelText` / `ErrorText` (each a fixed style+color
  combo, so a design change is made once, not re-decided per screen).
