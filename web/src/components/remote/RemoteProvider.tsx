import { createContext, lazy, Suspense, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import {
  controlDevice,
  getRemoteDevices,
  playOnDevice,
  resolvePlayTarget,
  type RemoteDevice,
  type RemoteMessage,
  type Session,
  type SyncMessage,
} from '../../core'
import { RemoteSocket } from '../../platform/web/remoteSocket'
import { useMusicIfAny } from '../music/MusicProvider'
import { CloseIcon, DeviceIcon } from '../icons'
import type { Navigate } from '../route'
import type { PlaybackController, PlaybackKind } from './controller'
import { t } from '../../i18n'

/** The remote itself: only fetched when there is something on another device to control. */
const RemoteBar = lazy(() => import('./RemoteBar').then((m) => ({ default: m.RemoteBar })))

/**
 * "Play on…": the other devices of the account that can be told what to play (the TV app, this web app on a phone or another computer), a
 * small remote for the one being controlled, and the other way round: this browser listens for what other devices tell it to do, so a
 * song or a movie can be started here, paused, moved, from any of them.
 */
export interface RemoteApi {
  devices: RemoteDevice[] | null
  /** Asks the server which devices can be controlled right now. */
  refresh: () => Promise<void>
  /** Starts a title on a device and shows its remote. Throws a readable error when the device cannot be reached. */
  playOn: (device: RemoteDevice, itemId: string) => Promise<void>
  /** Hands what is playing on this device over to another one (same place, same song) and stops it here. */
  sendCurrent: (device: RemoteDevice) => Promise<void>
  /** Lets a player offer itself to be driven by commands from other devices. Pass null when it goes away. */
  register: (kind: PlaybackKind, controller: PlaybackController | null) => void
  /** Hears what the server says about the group this device watches with (see the SyncPlay provider). Returns what stops listening. */
  subscribeSync: (listener: (message: SyncMessage) => void) => () => void
}

const RemoteContext = createContext<RemoteApi | null>(null)

/** Null where there is no provider (tests, pages shown on their own): the "Play on" button then simply does not appear. */
export function useRemote(): RemoteApi | null {
  return useContext(RemoteContext)
}

/** Registers a player with the remote-control layer for as long as it is mounted. Does nothing where there is no provider. */
export function useRegisterPlayback(kind: PlaybackKind, controller: PlaybackController | null): void {
  const remote = useRemote()
  const register = remote?.register
  useEffect(() => {
    if (!register || !controller) return
    register(kind, controller)
    return () => register(kind, null)
  }, [register, kind, controller])
}

/** Fired on `window` when the server says the account's watch data changed (see `App.tsx`, which refreshes its rows). */
export const USER_DATA_CHANGED = 'jellyflix:user-data-changed'

const FOLLOW_MS = 3000
/** How often to look for a device that started playing while nothing is being followed. */
const WATCH_MS = 15_000
/** And how often when the account has no other device open at all: most of the time, so it should cost next to nothing. */
const ALONE_MS = 60_000
const NOTICE_MS = 7000

export function RemoteProvider({ session, go, children }: { session: Session; go: Navigate; children: ReactNode }) {
  const music = useMusicIfAny()
  const [devices, setDevices] = useState<RemoteDevice[] | null>(null)
  const [targetId, setTargetId] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  /** What was put away, stopped or brought over here: a device goes on reporting it for a moment, and that is not something to offer. */
  const [dismissed, setDismissed] = useState<string | null>(null)
  const alive = useRef(true)
  useEffect(() => {
    alive.current = true
    return () => {
      alive.current = false
    }
  }, [])

  // ---- the players that can be driven from other devices ------------------------------------------------------------

  const syncListeners = useRef(new Set<(message: SyncMessage) => void>())
  const subscribeSync = useCallback((listener: (message: SyncMessage) => void) => {
    syncListeners.current.add(listener)
    return () => void syncListeners.current.delete(listener)
  }, [])

  const controllers = useRef<{ video: PlaybackController | null; audio: PlaybackController | null }>({ video: null, audio: null })
  const register = useCallback((kind: PlaybackKind, controller: PlaybackController | null) => {
    controllers.current[kind] = controller
  }, [])

  useEffect(() => {
    if (!music) return
    const audio: PlaybackController = {
      pause: () => music.pause(),
      resume: () => music.resume(),
      toggle: () => music.toggle(),
      stop: () => music.clear(),
      seek: (seconds) => music.seek(seconds),
      skip: (delta) => music.seek(music.getPosition() + delta),
      next: () => music.next(),
      previous: () => music.previous(),
      setVolume: (level) => music.setVolume(level),
      setMuted: (muted) => (muted === 'toggle' ? music.toggleMute() : music.setMuted(muted)),
      snapshot: () => {
        const queue = music.getState().queue
        if (!queue || !music.current) return null
        return { itemIds: queue.items.slice(queue.index).map((item) => item.track.id), startIndex: 0, positionSeconds: music.getPosition() }
      },
    }
    const held = controllers.current
    held.audio = audio
    return () => {
      if (held.audio === audio) held.audio = null
    }
  }, [music])

  /** The player that is doing something now: the video if there is one (it pauses the music), else the music when a song is loaded. */
  const active = useCallback((): PlaybackController | null => {
    const { video, audio } = controllers.current
    return video ?? (audio?.snapshot() ? audio : null)
  }, [])

  // ---- following another device -------------------------------------------------------------------------------------

  // The device being controlled, kept in a ref too so a refresh can notice that it has gone away.
  const targetRef = useRef<string | null>(null)
  const follow = useCallback((id: string | null) => {
    targetRef.current = id
    setTargetId(id)
  }, [])

  const unfollow = useCallback(() => follow(null), [follow])

  const refresh = useCallback(async () => {
    try {
      const list = await getRemoteDevices(session)
      if (!alive.current) return
      // The same answer as before is not a change: nothing on the page is drawn again for it.
      setDevices((before) => (before && JSON.stringify(before) === JSON.stringify(list) ? before : list))
      if (targetRef.current && !list.some((d) => d.id === targetRef.current)) {
        follow(null)
        setNotice(t('The device went away.'))
      }
    } catch {
      if (alive.current) setDevices([])
    }
  }, [session, follow])

  const playOn = useCallback(
    async (device: RemoteDevice, itemId: string) => {
      try {
        await playOnDevice(session, device.id, itemId)
      } catch {
        throw new Error(t('Could not reach {device}.', { device: device.name }))
      }
      setNotice(null)
      setDismissed(null)
      follow(device.id)
      void refresh()
    },
    [session, refresh, follow],
  )

  const sendCurrent = useCallback(
    async (device: RemoteDevice) => {
      const player = active()
      const snapshot = player?.snapshot()
      if (!player || !snapshot) throw new Error(t('Nothing is playing here.'))
      try {
        await playOnDevice(session, device.id, snapshot.itemIds, snapshot.positionSeconds, snapshot.startIndex)
      } catch {
        throw new Error(t('Could not reach {device}.', { device: device.name }))
      }
      // It plays over there now; here it stops (a video closes its page).
      await player.stop()
      setNotice(null)
      follow(device.id)
      void refresh()
    },
    [session, active, refresh, follow],
  )

  // ---- being controlled ---------------------------------------------------------------------------------------------

  /** Starts what another device (or "play here") asked for: a movie opens the player, songs go to the music player. */
  const startHere = useCallback(
    async (itemIds: string[], startIndex: number, startSeconds: number, mode: 'now' | 'next' | 'last') => {
      const target = await resolvePlayTarget(session, itemIds)
      if (target.kind === 'video') {
        music?.pause()
        go({ page: 'play', id: target.itemId, startOver: false, ...(startSeconds > 0 ? { startAt: startSeconds } : {}) })
        return
      }
      if (target.kind === 'audio' && music) {
        if (mode === 'next') {
          music.playNext(target.tracks)
        } else if (mode === 'last') {
          music.enqueue(target.tracks)
        } else {
          // Songs replace a movie that is playing here.
          if (controllers.current.video) await controllers.current.video.stop()
          const wanted = itemIds[startIndex]
          music.play(target.tracks, Math.max(0, target.tracks.findIndex((track) => track.id === wanted)), { startSeconds })
        }
        return
      }
      throw new Error('unsupported')
    },
    [session, music, go],
  )

  const handleMessage = useCallback(
    async (message: RemoteMessage) => {
      switch (message.kind) {
        case 'play':
          try {
            await startHere(message.itemIds, message.startIndex, message.startSeconds, message.mode)
          } catch {
            setNotice(t('This device could not play what was sent.'))
          }
          return
        case 'playstate': {
          const player = active()
          if (!player) return
          switch (message.command) {
            case 'pause':
              return player.pause()
            case 'resume':
              return player.resume()
            case 'toggle':
              return player.toggle()
            case 'stop':
              return void player.stop()
            case 'next':
              return player.next()
            case 'previous':
              return player.previous()
            case 'seek':
              return player.seek(message.seekSeconds)
            case 'rewind':
              return player.skip(-10)
            case 'forward':
              return player.skip(30)
          }
          return
        }
        case 'volume':
          return active()?.setVolume(message.level) ?? music?.setVolume(message.level)
        case 'mute':
          return active()?.setMuted(message.mute) ?? (message.mute === 'toggle' ? music?.toggleMute() : music?.setMuted(message.mute))
        case 'message':
          setNotice(message.header ? `${message.header}: ${message.text}` : message.text)
          return
        case 'keepAlive':
          return
        case 'userData':
          window.dispatchEvent(new Event(USER_DATA_CHANGED))
          return
        case 'sync':
          for (const listener of syncListeners.current) listener(message.message)
          return
      }
    },
    [startHere, active, music],
  )
  const handleRef = useRef(handleMessage)
  useEffect(() => {
    handleRef.current = handleMessage
  }, [handleMessage])

  // Listen for what other devices tell this one to do, for as long as this session is open.
  useEffect(() => {
    const socket = new RemoteSocket(session, (message) => void handleRef.current(message))
    socket.start()
    const wake = () => {
      if (document.visibilityState === 'visible') socket.nudge()
    }
    document.addEventListener('visibilitychange', wake)
    window.addEventListener('online', wake)
    return () => {
      document.removeEventListener('visibilitychange', wake)
      window.removeEventListener('online', wake)
      socket.stop()
    }
  }, [session])

  // Pulls what another device is playing over to this one, and stops it there.
  const putAway = useCallback(
    (device: RemoteDevice) => {
      setDismissed(`${device.id}:${device.nowPlaying?.itemId}`)
      follow(null)
    },
    [follow],
  )
  const playHere = useCallback(
    async (device: RemoteDevice) => {
      const playing = device.nowPlaying
      if (!playing) return
      await startHere([playing.itemId], 0, playing.positionSeconds, 'now')
      try {
        await controlDevice(session, device.id, 'stop')
      } catch {
        // It is already playing here; a device that cannot be stopped is not worth an error.
      }
      putAway(device)
    },
    [session, startHere, putAway],
  )

  // While a device is being controlled, follow what it is doing; otherwise look now and then for one that started playing.
  const alone = devices?.length === 0
  useEffect(() => {
    const timer = window.setInterval(() => {
      if (document.visibilityState === 'visible') void refresh()
    }, targetId ? FOLLOW_MS : alone ? ALONE_MS : WATCH_MS)
    return () => window.clearInterval(timer)
  }, [targetId, alone, refresh])
  const target = devices?.find((d) => d.id === targetId) ?? null

  // Look once when the page opens and again whenever the tab comes back, so a device that is already playing can be picked up.
  useEffect(() => {
    const first = window.setTimeout(() => void refresh(), 0)
    const onVisible = () => {
      if (document.visibilityState === 'visible') void refresh()
    }
    document.addEventListener('visibilitychange', onVisible)
    return () => {
      window.clearTimeout(first)
      document.removeEventListener('visibilitychange', onVisible)
    }
  }, [refresh])

  useEffect(() => {
    if (!notice) return
    const timer = window.setTimeout(() => setNotice(null), NOTICE_MS)
    return () => window.clearTimeout(timer)
  }, [notice])

  // A title the user put away is not offered again until something else plays.
  const busyDevice = target
    ? null
    : (devices?.find((d) => d.nowPlaying && `${d.id}:${d.nowPlaying.itemId}` !== dismissed) ?? null)

  const value = useMemo<RemoteApi>(() => ({ devices, refresh, playOn, sendCurrent, register, subscribeSync }), [devices, refresh, playOn, sendCurrent, register, subscribeSync])

  return (
    <RemoteContext.Provider value={value}>
      {children}
      {/* Closing the remote leaves the pill, which opens it again; the pill has its own button to put it away. */}
      {target && (
        <Suspense fallback={null}>
          <RemoteBar key={target.id} session={session} device={target} onClose={unfollow} onStopped={putAway} onChanged={refresh} onPlayHere={playHere} />
        </Suspense>
      )}
      {busyDevice?.nowPlaying && (
        <div className="fixed bottom-[calc(1rem+var(--nav-h)+var(--bottom-inset))] right-[max(1rem,var(--safe-x))] z-40 flex max-w-[min(24rem,calc(100vw-2rem))] items-center rounded-full border border-white/10 bg-[var(--color-surface)]/95 pr-1 shadow-[0_12px_40px_-16px_rgba(0,0,0,0.9)] backdrop-blur-xl">
          <button
            type="button"
            className="flex min-w-0 items-center gap-2.5 rounded-full py-2.5 pl-4 pr-2 text-sm font-medium text-neutral-100 transition hover:text-white pointer-coarse:py-3"
            onClick={() => follow(busyDevice.id)}
          >
            <span className="shrink-0 text-[var(--color-accent)]">
              <DeviceIcon kind={busyDevice.kind} />
            </span>
            <span className="truncate">{t('On {device}: {title}', { device: busyDevice.name, title: busyDevice.nowPlaying.title })}</span>
          </button>
          <button
            type="button"
            className="btn-ghost shrink-0 px-2 py-2"
            aria-label={t('Hide')}
            title={t('Hide')}
            onClick={() => setDismissed(`${busyDevice.id}:${busyDevice.nowPlaying?.itemId}`)}
          >
            <CloseIcon />
          </button>
        </div>
      )}
      {notice && !target && (
        <p role="status" className="alert-info fixed bottom-[calc(1rem+var(--nav-h)+var(--bottom-inset))] right-[max(1rem,var(--safe-x))] z-40 max-w-xs sm:bottom-auto sm:top-[calc(var(--header-h)+0.5rem)]">
          {notice}
        </p>
      )}
    </RemoteContext.Provider>
  )
}
