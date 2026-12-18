# Jellyflix TV: style audit

Date: 2026-12-18. Scope: how the TV app looks (not features or behaviour). Method: every main screen captured on the Google TV emulator (1920×1080, 320 dpi, so the layout is 960×540 dp) against the real test library, plus a read of the Compose code in `tv/app/src/main/java/app/jellyflix/tv/ui/`. Guidance applied: the `impeccable` skill (critique and native-audit playbooks, Android reference) the `design-taste-frontend` skill (its rules on labels, badges, glow and colour) and the `ui-ux-pro-max` skill (semantic colour tokens instead of raw hex, visible focus, timing per transition, its font search). The surface is in impeccable's *Experience* mode: the visitor is inside the work, so the artwork should lead and the interface should step back.

## Score

| # | Area | Score (0–4) | Key finding |
|---|------|-------------|-------------|
| 1 | Visual hierarchy | 2 | Title pages and Settings put many controls at the same weight; Play does not dominate |
| 2 | Typography | 1 | 20 different font sizes (9–64 sp), the system font only, no type scale |
| 3 | Colour and theming | 3 | Good palette tokens with computed contrast; ~25 raw hex colours outside them; weak "selected" state |
| 4 | Components and focus | 2 | Four different focus looks (blue ring, white fill, Material outline, inverted accent) |
| 5 | Layout and density | 2 | Posters are large (5½ per row on Home); titles and years under every card add clutter |
| 6 | Imagery | 2 | Backdrops are dimmed to 30–50 % and covered by two gradients; no title logos; no poster on the title page |
| 7 | Motion | 1 | Pages and tabs cut with no transition; only the banner crossfades |
| 8 | TV conformance | 3 | D-pad first and readable from the sofa; some phone patterns remain (Material text field, half-screen keyboard, full-width dialog rows) |
| **Total** | | **16/32** | **Acceptable: solid foundations, needs a visual system on top** |

## Verdict

It reads as a carefully built app, not a ported website: the black canvas, the rounded pills, the remote-first focus and the theme system are good bones. What keeps it from looking professional is the lack of a **visual system**. Sizes, radii, colours and focus styles were chosen screen by screen, so nothing quite lines up, and the most important thing on each screen (the artwork, the Play button) is no louder than the rest. Several patterns also date it: small all-caps "eyebrow" labels, accent bars before every section title, a glowing logo, and everything in pill buttons.

## Findings

### P1: fix first (they shape every screen)

**1. No type system**
- *Where:* everywhere; `fontSize = …sp` is written by hand 290 times with 20 distinct values (15, 14, 16, 13, 18, 17, 20, 12, 26, 30…). There is no font in `res/font`, so it is plain Roboto.
- *Impact:* the hierarchy is flat (34–38 sp titles, then almost everything is 13–18 sp), and near-identical sizes (13/14/15/16/17) look like mistakes from the sofa.
- *Fix:* a TV type scale as tokens in `Theme.kt`, used through the Material `Typography`, for example: Display 44 · Headline 30 · Title 22 · Body 17 · Label 15 · Caption 13 (sp), with two weights (Regular and SemiBold). Add one brand family with good figures and a large x-height in `res/font`: **Inter** (OFL) is the first choice, and the `ui-ux-pro-max` font search also picks it, as a single family, for dark streaming interfaces (700 with slightly tight tracking for display, 600 for headings, 400 for body). Figtree or Manrope are the alternatives. Then replace the hand-written sizes screen by screen.
- *Command:* `impeccable typeset`

**2. The title page has no hierarchy**
- *Where:* `DetailScreen.kt`. Seven pills of equal weight (Play, Watch together, Mark as watched, Add to favorites, Trailer, I like it, Not for me) wrap onto two lines; the title is plain text; the backdrop is at 50 % opacity under two gradients, so the picture looks muddy; there is no poster.
- *Impact:* the page looks like a form, and the one thing people come for (Play) gets lost.
- *Fix:* one large primary Play/Resume button (icon + label, with resume progress), then a row of round icon buttons for the rest (watched, favourite, like, dislike, trailer, together) that show their name when focused. Use the title's **logo image** (Jellyfin has the Logo image type) instead of the text title when it exists. Show the backdrop at full strength with one directional scrim (dark at left and bottom only). Put the "Plays as" line in small monochrome tags (4K · HDR · 5.1 · ES).
- *Command:* `impeccable shape`, then `impeccable layout`

**3. Settings is a wall of pills**
- *Where:* `SettingsScreen.kt`. Every option is a row of pills (up to 6 per row), the tab row cuts its last tab ("S…"), and the selected choice (accent at 28 % on black) is hard to tell from the others (dark grey).
- *Impact:* hard to scan, and it is not clear what is currently chosen.
- *Fix:* the standard TV settings layout: categories in a list on the left, the settings of the chosen category on the right as rows of *name + current value*, and a choice opening a short list with a check mark. On/off becomes a real switch.
- *Command:* `impeccable distill`, then `impeccable layout`

**4. Four different focus styles**
- *Where:* cards get a blue 3 dp border and 1.06 scale (`MediaCard`); pills and the side menu fill white; the search field uses a blue Material outline; the accent Play button turns white and loses its colour.
- *Impact:* the remote's position is the most important state on a TV, and here it looks different on every control.
- *Fix:* one focus spec: buttons fill white with dark text (keep), cards scale to about 1.08 with a 2–3 dp **white** ring and a soft shadow, and the Play button keeps a lighter accent on focus instead of turning white. Put it in one place (a `FocusStyle` object) and use it everywhere.
- *Command:* `impeccable polish`

**5. Dated decoration**
- *Where:* the uppercase chips ("MOVIE", "RANDOM MOVIE") in `Hero.kt` and `Discover.kt`, the accent bar before every `SectionTitle`, and the glow around the jellyfish logo.
- *Impact:* these are web-template patterns (the taste skill calls out eyebrows, uppercase labels, badges and glow); they compete with the artwork and make the app look generic.
- *Fix:* remove the chips (the artwork already says it is a movie), make section titles plain SemiBold text with no bar, and use the logo without glow at small sizes.
- *Command:* `impeccable quieter`

**6. Cards are big and busy**
- *Where:* `MediaCard`: posters are 150×225 dp, so Home shows 5½ per row; each card carries a title and a year.
- *Impact:* less to browse per screen than any streaming app, and two lines of text under every poster add noise. The poster art already carries the name.
- *Fix:* default to about 7 posters per row on Home (the *Compact* size, or a new default around 128 dp wide), hide titles under posters by default, and show the focused title's name and facts once, above the row or in the banner area. Keep the setting for people who want titles.
- *Command:* `impeccable layout`

### P2: next pass

**7. Side menu details** (from today's change)
- Its shade dims the first letter of the content beside it (the shade reaches 104 dp, the content starts at 88 dp).
- Entering the menu lands on the last item you were on, not on the section you are in.
- The selected section is a large navy circle when closed; an accent-coloured icon with a small marker reads cleaner.
- *Command:* `impeccable polish`

**8. The banner**
- *Where:* `Hero.kt`. Chip + title + facts + a 3-line description + two buttons, with the page dots far away at the right edge; the banner is 400 dp of a 540 dp screen but the bottom fade is abrupt.
- *Fix:* the title logo when there is one, a 2-line description, the dots (or a thin progress bar) under the buttons, and a longer, softer fade into the rows.
- *Command:* `impeccable layout`

**9. The Discover card**
- *Where:* `Discover.kt`. A wide dark panel with a small poster, an uppercase chip and a lot of empty space; the backdrop is at 30 %.
- *Fix:* make it a landscape "spotlight" card with the backdrop at full strength and the text on a scrim, or fold the random pick into a row of normal cards with a dice button.
- *Command:* `impeccable bolder`

**10. Radii and raw colours**
- 13 different corner radii (2, 3, 4, 5, 6, 8, 10, 12, 14, 16, 18, 20, 24 dp) and about 25 hard-coded colours (`0xFFFFB4B4` ×13 for errors, `0xFFDDDDDD` ×8 for text, several blacks at different alphas).
- *Fix:* radius tokens (small 8, card 12, panel 20, pill full) and colour roles for text (primary, secondary, disabled), error and scrim in `Palette`.
- *Command:* `impeccable extract`

**11. Search looks like a phone**
- *Where:* `SearchScreen.kt`. A Material outlined text field and the system keyboard covering half the screen; the empty state is one grey line.
- *Fix:* a large pill-shaped field, results as a poster grid that fills as you type, and an empty state with recent searches and genres to browse.
- *Command:* `impeccable onboard`

**12. Dialogs are too wide**
- *Where:* `Dialogs.kt`. The card menu is 600 dp wide with full-width rows for five short actions.
- *Fix:* a side panel from the right (about 380 dp) with an icon per action and the title's poster at the top.
- *Command:* `impeccable layout`

### P3: polish

**13. No page motion.** Tabs and pages cut instantly; add a quick fade-through (150–200 ms) between pages and tabs, and keep the crossfade off when the system's animations are turned off. *Command:* `impeccable animate`

**14. Cast row is oversized.** 120 dp circles with names that scroll; 96 dp with the role under the name fits more and calmer. *Command:* `impeccable layout`

## Patterns behind the findings

- **No tokens below the palette.** Colours are tokenized (and well: accent contrast is computed), but type, spacing, radii and focus are not, so every screen re-decides them. Adding these tokens first makes every later fix smaller.
- **Everything is a pill.** Sort choices, filters, settings values, actions and tabs all use the same `Pill`, so nothing signals what kind of control it is or how important it is.
- **Artwork is held back.** Backdrops are dimmed and double-scrimmed on every screen that shows one, which makes the app darker and flatter than the art it shows.

## What works (keep it)

- `Palette` and `resolveTheme`: themes the viewer can change, with text contrast computed against the surface.
- A pure black canvas that suits OLED TVs and lets the posters glow.
- Remote-first details: focus returns to the card you left, long titles scroll when focused, the banner pauses while focused.
- One shared `Pill`/`MediaCard` component set, which makes a system-wide restyle cheap.
- Text size and screen-margin settings for TVs that crop the picture.

## Recommended order

1. **[P1] `impeccable typeset` + `impeccable extract`**: the type scale, a brand font, spacing/radius/colour tokens and one focus spec.
2. **[P1] `impeccable quieter`**: remove the chips, section bars and logo glow.
3. **[P1] `impeccable layout`**: smaller, title-less cards by default and the focused-title line.
4. **[P1] `impeccable shape`**: redesign the title page (primary Play, icon actions, logo, full-strength backdrop).
5. **[P1] `impeccable distill`**: Settings as a two-pane list.
6. **[P2] `impeccable polish`** on the side menu, then the banner, Discover, Search and dialogs.
7. **[P3] `impeccable animate`**: page transitions.
8. **`impeccable polish`**: a last pass on every screen at 1080p, with the text size at its largest setting too.

Notes: the emulator shows the 1080p / 320 dpi case only; a real TV and the 4K case still need checking. The impeccable context loader was not run (it downloads its own engine), so this audit was made from the code, the screenshots and `PRODUCT.md`.
