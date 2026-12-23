import { useEffect, useRef, useState } from 'react'
import { controlDevice, formatTime, seekDevice, setDeviceVolume, type RemoteCommand, type RemoteDevice, type RemoteNowPlaying, type Session } from '../../core'
import { t } from '../../i18n'
import { CloseIcon, DeviceIcon, Forward10Icon, PauseIcon, PlayIcon, Rewind10Icon, SkipNextIcon, SkipPreviousIcon, StopIcon, VolumeIcon } from '../icons'
import { Range } from '../music/controls'

const STEP_SECONDS = 10
/** How long what was asked for is shown before the device's own word is taken again: it reports only every few seconds. */
const TRUST_MS = 5000
/** How long the remote waits with nothing playing before it goes: between two episodes, and for a device that never starts. */
const ENDED_MS = 8000
const NEVER_STARTED_MS = 45_000

/** What the person has just asked for and the device has not reported yet. */
type Asked = { itemId: string; paused?: boolean; position?: number }

/**
 * Where the title is right now. The device says so every few seconds at best, so in between the time is counted here; it starts again from
 * the device's figure each time that one changes.
 */
function useClock(itemId: string, position: number, duration: number, paused: boolean): number {
  const from = `${itemId}:${position}:${paused}`
  const [counted, setCounted] = useState({ from: '', seconds: 0 })
  useEffect(() => {
    if (paused) return
    const start = performance.now()
    const timer = window.setInterval(() => setCounted({ from, seconds: (performance.now() - start) / 1000 }), 1000)
    return () => window.clearInterval(timer)
  }, [from, paused])
  return Math.min(duration, position + (counted.from === from ? counted.seconds : 0))
}

/** The remote for what is playing on another device: its poster, where it is, and the buttons to move it. */
export function RemoteBar({
  session,
  device,
  onClose,
  onStopped,
  onChanged,
  onPlayHere,
}: {
  session: Session
  device: RemoteDevice
  onClose: () => void
  /** The person stopped it: there is nothing left to control, whatever the device still reports for a moment. */
  onStopped: (device: RemoteDevice) => void
  onChanged: () => Promise<void>
  onPlayHere: (device: RemoteDevice) => Promise<void>
}) {
  const [error, setError] = useState<string | null>(null)
  const [asked, setAsked] = useState<Asked | null>(null)
  const forget = useRef(0)
  useEffect(() => () => window.clearTimeout(forget.current), [])
  const playing = device.nowPlaying

  // A device that has finished (or was stopped from somewhere else) has nothing left to control.
  const [started, setStarted] = useState(false)
  if (playing && !started) setStarted(true)
  const idle = !playing
  useEffect(() => {
    if (!idle) return
    const timer = window.setTimeout(onClose, started ? ENDED_MS : NEVER_STARTED_MS)
    return () => window.clearTimeout(timer)
  }, [idle, started, onClose])

  async function send(action: () => Promise<void>, expect?: Asked) {
    setError(null)
    if (expect) {
      // The button answers at once; the device is asked behind it.
      setAsked((before) => (before?.itemId === expect.itemId ? { ...before, ...expect } : expect))
      window.clearTimeout(forget.current)
      forget.current = window.setTimeout(() => setAsked(null), TRUST_MS)
    }
    try {
      await action()
      await onChanged()
    } catch {
      setAsked(null)
      setError(t('Could not reach {device}.', { device: device.name }))
    }
  }

  return (
    <section
      aria-label={t('Playing on {device}', { device: device.name })}
      className="fixed inset-x-[max(1rem,var(--safe-x))] bottom-[calc(1rem+var(--nav-h)+var(--bottom-inset))] z-40 rounded-2xl border border-white/10 bg-[var(--color-surface)]/95 p-4 shadow-[0_20px_60px_-20px_rgba(0,0,0,0.9)] backdrop-blur-xl sm:left-auto sm:w-[23rem]"
    >
      <div className="flex items-start gap-3.5">
        <Artwork playing={playing} />
        <div className="min-w-0 flex-1 self-center">
          <p className="flex items-center gap-1.5 text-xs font-medium text-[var(--color-accent)] [&>svg]:h-4 [&>svg]:w-4 [&>svg]:shrink-0">
            <DeviceIcon kind={device.kind} />
            <span className="truncate">{device.name}</span>
          </p>
          <div aria-live="polite">
            <p className="mt-1 line-clamp-2 font-semibold leading-snug text-white">{playing ? playing.name : started ? t('Nothing is playing.') : t('Starting…')}</p>
            {playing?.detail && <p className="mt-0.5 truncate text-sm text-neutral-400">{playing.detail}</p>}
          </div>
        </div>
        <button type="button" className="btn-ghost -mr-2 -mt-2 px-2.5 py-2.5" aria-label={t('Close')} title={t('Close')} onClick={onClose}>
          <CloseIcon />
        </button>
      </div>

      {playing && (
        <Transport
          playing={playing}
          asked={asked?.itemId === playing.itemId ? asked : null}
          onStop={() =>
            void send(async () => {
              await controlDevice(session, device.id, 'stop')
              onStopped(device)
            })
          }
          onCommand={(name) => void send(() => controlDevice(session, device.id, name), name === 'pause' || name === 'resume' ? { itemId: playing.itemId, paused: name === 'pause' } : undefined)}
          onSeek={(seconds) => {
            const position = Math.min(Math.max(0, seconds), playing.durationSeconds || Infinity)
            void send(() => seekDevice(session, device.id, position), { itemId: playing.itemId, position })
          }}
        />
      )}

      {playing && device.volume !== null && <Volume level={device.volume} onChange={(level) => void send(() => setDeviceVolume(session, device.id, level))} />}

      {playing && (
        <button
          type="button"
          className="btn mt-4 w-full"
          onClick={() => {
            setError(null)
            void onPlayHere(device).catch(() => setError(t('This device could not play what was sent.')))
          }}
        >
          {t('Play here')}
        </button>
      )}
      {error && (
        <p role="alert" className="alert-error mt-3">
          {error}
        </p>
      )}
    </section>
  )
}

/** The poster of a film or a series, or a song's cover; a quiet plate of the same size when there is none. */
function Artwork({ playing }: { playing: RemoteNowPlaying | null }) {
  const [broken, setBroken] = useState<string | null>(null)
  const shape = playing?.mediaType === 'Audio' ? 'aspect-square w-16' : 'aspect-[2/3] w-14'
  const url = playing?.imageUrl
  return (
    <div className={`${shape} shrink-0 overflow-hidden rounded-lg bg-[var(--color-surface-3)]`}>
      {url && url !== broken && <img src={url} alt="" className="h-full w-full object-cover" onError={() => setBroken(url)} />}
    </div>
  )
}

/** The bar that shows where it is and moves it, and the buttons: back, play or pause, forward, stop, and next where something can follow. */
function Transport({
  playing,
  asked,
  onStop,
  onCommand,
  onSeek,
}: {
  playing: RemoteNowPlaying
  asked: Asked | null
  onStop: () => void
  onCommand: (name: Exclude<RemoteCommand, 'stop'>) => void
  onSeek: (seconds: number) => void
}) {
  const paused = asked?.paused ?? playing.paused
  const now = useClock(playing.itemId, asked?.position ?? playing.positionSeconds, playing.durationSeconds, paused)
  // While the thumb is held the bar shows where the finger is, not where the other device is.
  const [held, setHeld] = useState<number | null>(null)
  const shown = held ?? now
  const music = playing.mediaType === 'Audio'
  const next = music ? t('Next song') : t('Next episode')

  return (
    <>
      {playing.durationSeconds > 0 && (
        <div className="mt-3">
          <Range
            label={t('Position')}
            value={Math.floor(shown)}
            max={Math.floor(playing.durationSeconds)}
            step={5}
            valueText={`${formatTime(shown)} / ${formatTime(playing.durationSeconds)}`}
            className="block w-full"
            onChange={setHeld}
            onCommit={() => {
              if (held !== null) onSeek(held)
              setHeld(null)
            }}
          />
          <p className="flex justify-between text-xs tabular-nums text-neutral-400" aria-hidden="true">
            <span>{formatTime(shown)}</span>
            <span>{formatTime(playing.durationSeconds)}</span>
          </p>
        </div>
      )}
      <div className="mt-2 flex items-center justify-center gap-2.5">
        <button type="button" className="btn-icon" aria-label={t('Stop')} title={t('Stop')} onClick={onStop}>
          <StopIcon />
        </button>
        {music ? (
          <button type="button" className="btn-icon" aria-label={t('Previous song')} title={t('Previous song')} onClick={() => onCommand('previous')}>
            <SkipPreviousIcon />
          </button>
        ) : (
          <button type="button" className="btn-icon" aria-label={t('Back 10 seconds')} title={t('Back 10 seconds')} onClick={() => onSeek(now - STEP_SECONDS)}>
            <Rewind10Icon />
          </button>
        )}
        <button
          type="button"
          className="btn-primary h-14 w-14 shrink-0 px-0"
          aria-label={paused ? t('Resume') : t('Pause')}
          title={paused ? t('Resume') : t('Pause')}
          onClick={() => onCommand(paused ? 'resume' : 'pause')}
        >
          {paused ? <PlayIcon /> : <PauseIcon />}
        </button>
        {!music && (
          <button type="button" className="btn-icon" aria-label={t('Forward 10 seconds')} title={t('Forward 10 seconds')} onClick={() => onSeek(now + STEP_SECONDS)}>
            <Forward10Icon />
          </button>
        )}
        {playing.hasNext ? (
          <button type="button" className="btn-icon" aria-label={next} title={next} onClick={() => onCommand('next')}>
            <SkipNextIcon />
          </button>
        ) : (
          // Keeps Play in the middle where nothing can follow (a film).
          <span className="w-10 pointer-coarse:w-11" />
        )}
      </div>
    </>
  )
}

/** How loud the other device plays. It is sent when the thumb is let go, so a drag is one message and not fifty. */
function Volume({ level, onChange }: { level: number; onChange: (level: number) => void }) {
  // Kept after it is let go, until the device reports another level: some take a while, and the thumb must not jump back meanwhile.
  const [held, setHeld] = useState<{ value: number; over: number; sent: boolean } | null>(null)
  const percent = Math.round((held?.over === level ? held.value : level) * 100)
  return (
    <div className="mt-3 flex items-center gap-3 text-neutral-400">
      <VolumeIcon />
      <Range
        label={t('Volume')}
        value={percent}
        max={100}
        step={5}
        valueText={`${percent}%`}
        className="min-w-0 flex-1"
        onChange={(value) => setHeld({ value: value / 100, over: level, sent: false })}
        onCommit={() => {
          if (!held || held.sent) return
          setHeld({ ...held, sent: true })
          onChange(held.value)
        }}
      />
    </div>
  )
}
