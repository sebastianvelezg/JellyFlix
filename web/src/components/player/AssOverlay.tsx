import { useEffect, useRef, type RefObject } from 'react'
import type JASSUB from 'jassub'

/**
 * Draws a styled subtitle script (`.ass`) over the video with libass, compiled to WebAssembly and run in a worker. The library, its
 * worker and its WebAssembly module are all files of this app (nothing comes from outside) and are only fetched when a styled
 * track is shown, so they are no part of the first screen.
 *
 * `offset` (seconds, positive = later) is the same sync setting as for plain subtitles. `onFail` is called when the renderer cannot
 * start, so the player can use the WebVTT instead.
 */
export function AssOverlay({
  videoRef,
  script,
  fonts,
  offset,
  onFail,
}: {
  videoRef: RefObject<HTMLVideoElement | null>
  script: string
  fonts: Uint8Array[]
  offset: number
  onFail: () => void
}) {
  const instance = useRef<JASSUB | null>(null)
  const offsetRef = useRef(offset)
  const failRef = useRef(onFail)
  useEffect(() => {
    failRef.current = onFail
  })

  useEffect(() => {
    const video = videoRef.current
    if (!video) return
    let cancelled = false
    let created: JASSUB | null = null
    ;(async () => {
      const { default: Renderer } = await import('jassub')
      if (cancelled) return
      created = new Renderer({
        video,
        subContent: script,
        fonts,
        // libass draws at the video's time plus this, so a later subtitle needs a negative number.
        timeOffset: -offsetRef.current,
        queryFonts: false,
        // The picture is never drawn bigger than 1080 lines (it is stretched to the screen): a 4K display would make it four times the work.
        maxRenderHeight: 1080,
      })
      await created.ready
      if (cancelled) {
        void created.destroy()
        return
      }
      instance.current = created
    })().catch((e: unknown) => {
      console.warn('The styled subtitles could not start, using plain ones:', e instanceof Error ? e.message : e)
      if (!cancelled) failRef.current()
    })
    return () => {
      cancelled = true
      instance.current = null
      void created?.destroy().catch(() => undefined)
    }
  }, [videoRef, script, fonts])

  // A new sync offset applies to the script already loaded.
  useEffect(() => {
    offsetRef.current = offset
    const current = instance.current
    if (!current) return
    current.timeOffset = -offset
    void current.resize(true).catch(() => undefined)
  }, [offset])

  return null
}
