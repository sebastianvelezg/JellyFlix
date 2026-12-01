import { useEffect, useState } from 'react'
import type { PlaybackPlan, Session } from '../../core'
import { fetchFontAttachments, fetchSubtitleAss } from '../../core/extra'

type Loaded = { key: string; script: string | null; fonts: Uint8Array[]; failed: boolean }

/**
 * Loads a styled (`.ass`) subtitle and the fonts that came in the video file. The result is keyed by (session, index), so
 * a stale one is never shown for a newer selection. When the script cannot be had (a server that does not hand it out as it
 * is, say) `failed` turns true and the player falls back to the converted WebVTT.
 */
export function useStyledSubtitle(session: Session, plan: PlaybackPlan, index: number | null) {
  const [loaded, setLoaded] = useState<Loaded | null>(null)
  const key = index === null ? '' : `${plan.playSessionId}:${index}`

  useEffect(() => {
    if (index === null) return
    let cancelled = false
    Promise.all([fetchSubtitleAss(session, plan, index), fetchFontAttachments(session, plan)])
      .then(([script, fonts]) => {
        if (!cancelled) setLoaded({ key, script, fonts, failed: false })
      })
      .catch((e: unknown) => {
        console.warn('Could not load the styled subtitles, using plain ones:', e instanceof Error ? e.message : e)
        if (!cancelled) setLoaded({ key, script: null, fonts: [], failed: true })
      })
    return () => {
      cancelled = true
    }
  }, [session, plan, index, key])

  const current = loaded?.key === key ? loaded : null
  return {
    script: current?.script ?? null,
    fonts: current?.fonts ?? [],
    failed: current?.failed ?? false,
    loading: index !== null && current === null,
  }
}
