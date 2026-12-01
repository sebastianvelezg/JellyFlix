import { getSubtitleApi } from '@jellyfin/sdk/lib/utils/api/subtitle-api'
import { getVideoApi } from '@jellyfin/sdk/lib/utils/api/video-api'
import type { Session } from './jellyfin'
import type { PlaybackPlan } from './playback'

/** The first request for an embedded subtitle can take long while the server extracts it (see `subtitles.ts`). */
const SUBTITLE_TIMEOUT_MS = 120_000

// Kept apart from `subtitles.ts` on purpose: the video API of the SDK is big, and only the player's lazy code needs it.
/** The biggest subtitle script, and the most font data, that styled subtitles will take. Real ones are far below both. */
const MAX_ASS_CHARS = 8 * 1024 * 1024
const MAX_FONT_BYTES = 24 * 1024 * 1024
const MAX_FONTS_TOTAL_BYTES = 96 * 1024 * 1024
const FONT_REQUESTS_AT_ONCE = 6

/**
 * Downloads one subtitle track in its original SubStation Alpha form (`.ass` / `.ssa`), with its styles, so a renderer
 * can draw it the way its author made it. The server converts nothing for an `.ass` track asked this way.
 */
export async function fetchSubtitleAss(session: Session, plan: PlaybackPlan, streamIndex: number): Promise<string> {
  const { data } = await getSubtitleApi(session.api).getSubtitle(
    { routeItemId: plan.itemId, routeMediaSourceId: plan.mediaSourceId, routeIndex: streamIndex, routeFormat: 'ass' },
    { responseType: 'text', timeout: SUBTITLE_TIMEOUT_MS },
  )
  const text = typeof data === 'string' ? data : await (data as Blob).text()
  if (text.length > MAX_ASS_CHARS) throw new Error('That subtitle file is too big.')
  if (!/\[Events\]/i.test(text)) throw new Error('The server did not return a styled subtitle.')
  return text
}

/**
 * The fonts that came inside the video file, for a styled subtitle. A font that cannot be read is skipped (the renderer then
 * uses its default one), so this never throws.
 */
export async function fetchFontAttachments(session: Session, plan: PlaybackPlan): Promise<Uint8Array[]> {
  const api = getVideoApi(session.api)
  const fonts = plan.fonts ?? []
  const found: Array<Uint8Array | null> = []
  // A few at a time: a file with forty fonts is not forty requests one after the other, and not forty at once either.
  for (let start = 0; start < fonts.length; start += FONT_REQUESTS_AT_ONCE) {
    const batch = await Promise.all(
      fonts.slice(start, start + FONT_REQUESTS_AT_ONCE).map(async (font) => {
        try {
          const { data } = await api.getAttachment(
            { videoId: plan.itemId, mediaSourceId: plan.mediaSourceId, index: font.index },
            { responseType: 'arraybuffer', timeout: 60_000 },
          )
          const bytes = new Uint8Array(data as unknown as ArrayBuffer)
          return bytes.byteLength === 0 || bytes.byteLength > MAX_FONT_BYTES ? null : bytes
        } catch {
          // A missing font only changes how some letters look.
          return null
        }
      }),
    )
    found.push(...batch)
  }
  // In the order the file lists them, until the total is reached.
  const out: Uint8Array[] = []
  let total = 0
  for (const bytes of found) {
    if (!bytes) continue
    total += bytes.byteLength
    if (total > MAX_FONTS_TOTAL_BYTES) break
    out.push(bytes)
  }
  return out
}
