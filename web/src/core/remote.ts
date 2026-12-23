import { getSessionApi } from '@jellyfin/sdk/lib/utils/api/session-api'
import { PlayCommand } from '@jellyfin/sdk/lib/generated-client/models/play-command'
import { PlaystateCommand } from '@jellyfin/sdk/lib/generated-client/models/playstate-command'
import { GeneralCommandType } from '@jellyfin/sdk/lib/generated-client/models/general-command-type'
import type { BaseItemDto } from '@jellyfin/sdk/lib/generated-client/models/base-item-dto'
import { itemImageUrl } from './images'
import type { Session } from './jellyfin'
import { episodeCode } from './shows'
import { secondsToTicks, ticksToSeconds } from './ticks'

/**
 * Other Jellyfin apps of the same user that can be told what to play: the TV app, once it is open, this web app in another browser or
 * on a phone, and any other client that offers remote control. The server lists them (`GET /Sessions`); nothing is installed or opened
 * on the other device by this client.
 */
export interface RemoteDevice {
  /** The server's id of the session (not the device id). */
  id: string
  name: string
  client: string
  /** What sort of screen it is, for the icon. */
  kind: DeviceKind
  nowPlaying: RemoteNowPlaying | null
  /** How loud it plays, from 0 to 1; null when it does not let others change it (a TV's volume is the TV's own). */
  volume: number | null
}

export interface RemoteNowPlaying {
  itemId: string
  /** All of it on one line: "The Series · The episode". */
  title: string
  /** What it is called on its own: the movie, the series or the song. */
  name: string
  /** The line under the name: the episode, or who sings. Empty for a movie. */
  detail: string
  /** Its poster or cover. */
  imageUrl: string | null
  positionSeconds: number
  durationSeconds: number
  paused: boolean
  /** `Audio` for music, `Video` for a movie or an episode. */
  mediaType: string
  /** Whether something can come after it (an episode, a song), so "next" means something. */
  hasNext: boolean
}

export type DeviceKind = 'tv' | 'phone' | 'computer'

/** Guesses the sort of device from what the server knows of it: the app (`Jellyflix TV`, `Jellyfin Android TV`...) and the name it gave itself. */
export function deviceKindOf(client: string, name: string): DeviceKind {
  if (/\btv\b|television|shield|chromecast|fire ?stick/i.test(`${client} ${name}`)) return 'tv'
  if (/iphone|ipad|android|phone|mobile|tablet/i.test(name)) return 'phone'
  return 'computer'
}

/** "S2 E5 · The one where…" for an episode, who sings it for a song. */
function detailOf(item: BaseItemDto): string {
  if (item.SeriesName) {
    const code = item.IndexNumber == null ? '' : episodeCode({ seasonNumber: item.ParentIndexNumber ?? undefined, episodeNumber: item.IndexNumber })
    return [code, item.Name].filter(Boolean).join(' \u00b7 ')
  }
  return item.MediaType === 'Audio' ? item.Artists?.length ? item.Artists.join(', ') : (item.AlbumArtist ?? '') : ''
}

/** The series' poster for an episode, the album's cover for a song, else the picture of the item itself. */
function pictureOf(serverUrl: string, item: BaseItemDto): string | null {
  const width = 160
  if (item.SeriesId && item.SeriesPrimaryImageTag) return itemImageUrl(serverUrl, item.SeriesId, 'Primary', { tag: item.SeriesPrimaryImageTag, width })
  if (item.AlbumId && item.AlbumPrimaryImageTag) return itemImageUrl(serverUrl, item.AlbumId, 'Primary', { tag: item.AlbumPrimaryImageTag, width })
  const own = item.ImageTags?.Primary
  return own && item.Id ? itemImageUrl(serverUrl, item.Id, 'Primary', { tag: own, width }) : null
}

/** What to show of the title a device plays. */
export function describePlaying(serverUrl: string, item: BaseItemDto): Pick<RemoteNowPlaying, 'title' | 'name' | 'detail' | 'imageUrl' | 'hasNext'> {
  const name = item.Name ?? ''
  return {
    title: item.SeriesName ? `${item.SeriesName} \u00b7 ${name}` : name,
    name: item.SeriesName || name,
    detail: detailOf(item),
    imageUrl: pictureOf(serverUrl, item),
    hasNext: item.Type !== 'Movie',
  }
}

/** The devices this account can control right now, never including this browser itself. */
export async function getRemoteDevices(session: Session): Promise<RemoteDevice[]> {
  const { data } = await getSessionApi(session.api).getSessions({ controllableByUserId: session.userId, activeWithinSeconds: 960 })
  return data
    .filter((s) => s.SupportsRemoteControl && s.Id && s.DeviceId !== session.deviceId)
    .map((s) => {
      const item = s.NowPlayingItem
      const volume = s.PlayState?.VolumeLevel
      return {
        id: s.Id as string,
        name: s.DeviceName || s.Client || 'Device',
        client: s.Client ?? '',
        kind: deviceKindOf(s.Client ?? '', s.DeviceName ?? ''),
        volume: s.SupportedCommands?.includes(GeneralCommandType.SetVolume) ? Math.min(100, Math.max(0, volume ?? 100)) / 100 : null,
        nowPlaying: item?.Id
          ? {
              itemId: item.Id,
              ...describePlaying(session.serverUrl, item),
              positionSeconds: ticksToSeconds(s.PlayState?.PositionTicks),
              durationSeconds: ticksToSeconds(item.RunTimeTicks),
              paused: s.PlayState?.IsPaused === true,
              mediaType: String(item.MediaType ?? ''),
            }
          : null,
      }
    })
}

/**
 * Starts a title (or a list of songs, in order) on another device, from [startSeconds] (0 lets the device resume where it was left).
 * [startIndex] is the song to begin with when a list is sent.
 */
export async function playOnDevice(
  session: Session,
  deviceSessionId: string,
  itemId: string | string[],
  startSeconds = 0,
  startIndex = 0,
): Promise<void> {
  await getSessionApi(session.api).play({
    sessionId: deviceSessionId,
    playCommand: PlayCommand.PlayNow,
    itemIds: Array.isArray(itemId) ? itemId : [itemId],
    startPositionTicks: startSeconds > 0 ? secondsToTicks(startSeconds) : undefined,
    startIndex: startIndex > 0 ? startIndex : undefined,
  })
}

export type RemoteCommand = 'pause' | 'resume' | 'stop' | 'next' | 'previous'

const COMMANDS: Record<RemoteCommand, PlaystateCommand> = {
  pause: PlaystateCommand.Pause,
  resume: PlaystateCommand.Unpause,
  stop: PlaystateCommand.Stop,
  next: PlaystateCommand.NextTrack,
  previous: PlaystateCommand.PreviousTrack,
}

export async function controlDevice(session: Session, deviceSessionId: string, command: RemoteCommand): Promise<void> {
  await getSessionApi(session.api).sendPlaystateCommand({ sessionId: deviceSessionId, command: COMMANDS[command] })
}

export async function seekDevice(session: Session, deviceSessionId: string, seconds: number): Promise<void> {
  await getSessionApi(session.api).sendPlaystateCommand({
    sessionId: deviceSessionId,
    command: PlaystateCommand.Seek,
    seekPositionTicks: secondsToTicks(Math.max(0, seconds)),
  })
}

/** Sets how loud a device plays, from 0 to 1. Only for one whose [RemoteDevice.volume] is known. */
export async function setDeviceVolume(session: Session, deviceSessionId: string, level: number): Promise<void> {
  await getSessionApi(session.api).sendFullGeneralCommand({
    sessionId: deviceSessionId,
    generalCommand: {
      Name: GeneralCommandType.SetVolume,
      ControllingUserId: session.userId,
      Arguments: { Volume: String(Math.round(Math.min(1, Math.max(0, level)) * 100)) },
    },
  })
}
