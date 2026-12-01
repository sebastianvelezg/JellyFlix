import { useEffect, useState, type RefObject } from 'react'
import { describePlayback, type PlaybackPlan } from '../../core'
import { t } from '../../i18n'

interface Reading {
  width: number
  height: number
  dropped: number
  total: number
  buffered: number
}

function read(video: HTMLVideoElement | null): Reading {
  const quality = video?.getVideoPlaybackQuality?.()
  let buffered = 0
  if (video) {
    for (let i = 0; i < video.buffered.length; i += 1) {
      if (video.currentTime >= video.buffered.start(i) && video.currentTime <= video.buffered.end(i)) buffered = video.buffered.end(i) - video.currentTime
    }
  }
  return { width: video?.videoWidth ?? 0, height: video?.videoHeight ?? 0, dropped: quality?.droppedVideoFrames ?? 0, total: quality?.totalVideoFrames ?? 0, buffered }
}

/**
 * The details of what is playing, for someone who wonders why a file stutters: how the server delivers it (as it is, or converted, and why),
 * the picture size, the frames the browser dropped and how much is ready ahead. It only reads the player; it sends nothing anywhere.
 */
export function PlaybackInfo({ videoRef, plan, speed }: { videoRef: RefObject<HTMLVideoElement | null>; plan: PlaybackPlan; speed: number }) {
  const [now, setNow] = useState<Reading>({ width: 0, height: 0, dropped: 0, total: 0, buffered: 0 })
  useEffect(() => {
    const update = () => setNow(read(videoRef.current))
    update()
    const timer = setInterval(update, 1000)
    return () => clearInterval(timer)
  }, [videoRef])

  const how = describePlayback(plan)
  const rows: Array<[string, string]> = [
    [t('Method'), how.method === 'direct' ? t('Plays as it is') : t('Converted by the server')],
    [t('Stream'), plan.protocol === 'hls' ? 'HLS' : plan.protocol === 'progressive' ? 'MP4' : t('Original file')],
  ]
  if (how.reasons.length > 0) rows.push([t('Reasons'), how.reasons.map((reason) => t(reason)).join('; ')])
  if (now.width > 0) rows.push([t('Picture'), `${now.width}×${now.height}`])
  if (now.total > 0) rows.push([t('Dropped frames'), `${now.dropped} / ${now.total}`])
  rows.push([t('Buffered'), `${now.buffered.toFixed(1)} s`])
  if (speed !== 1) rows.push([t('Speed'), `${speed}×`])

  return (
    <aside
      aria-label={t('Playback info')}
      data-testid="playback-info"
      className="pointer-events-none absolute left-4 top-4 z-20 max-w-sm rounded-xl bg-black/75 px-4 py-3 text-xs text-neutral-100 shadow-lg backdrop-blur"
    >
      <h2 className="mb-1.5 text-[11px] font-semibold uppercase tracking-wide text-neutral-400">{t('Playback info')}</h2>
      <dl className="grid grid-cols-[auto_1fr] gap-x-3 gap-y-1">
        {rows.map(([name, value]) => (
          <div key={name} className="contents">
            <dt className="text-neutral-400">{name}</dt>
            <dd className="min-w-0 break-words">{value}</dd>
          </div>
        ))}
      </dl>
    </aside>
  )
}
