// Stands in for the `lfa-ponyfill` package that JASSUB imports (see vite.config.ts). The real one runs a script when it is installed that
// downloads a font list from fonts.google.com and bundles it, and can look fonts up on the internet. Jellyflix draws styled subtitles with the
// fonts that came inside the video file and one default font, and never asks anything outside the user's own server (JASSUB is created with
// `queryFonts: false`); this keeps that door shut even if an option were changed by mistake.
export async function queryRemoteFonts() {
  return []
}
