import { EQ_BANDS, EQ_PRESET_IDS, EQ_RANGE, eqGainsFor, sanitizeEqPreset, type EqPresetId } from '../../core'
import { t } from '../../i18n'
import type { PlayerPrefs } from '../../platform/web/prefs'
import { Toggle } from '../SettingsParts'
import { useMusicIfAny } from './MusicProvider'

const PRESET_LABEL: Record<EqPresetId, () => string> = {
  flat: () => t('Flat'),
  bass: () => t('Bass boost'),
  treble: () => t('Treble boost'),
  vocal: () => t('Vocal'),
  rock: () => t('Rock'),
  classical: () => t('Classical'),
  loudness: () => t('Loudness'),
  custom: () => t('Custom'),
}

const bandName = (hz: number) => (hz >= 1000 ? `${hz / 1000} kHz` : `${hz} Hz`)

/**
 * The music equalizer (ten bands and some presets) and the volume leveling, in Settings > Playback. A change is stored and the music
 * player, if there is one, is told to take it at once (the song that is playing changes with it).
 */
export function EqualizerSettings({ player, updatePlayer }: { player: PlayerPrefs; updatePlayer: (patch: Partial<PlayerPrefs>) => void }) {
  const music = useMusicIfAny()
  const gains = eqGainsFor(player.eqPreset, player.eqCustom)

  const change = (patch: Partial<PlayerPrefs>) => {
    updatePlayer(patch)
    void music?.applySoundSettings()
  }

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <label htmlFor="eq-preset" className="text-sm font-medium text-neutral-100">
          {t('Equalizer')}
        </label>
        <select id="eq-preset" className="select" value={player.eqPreset} onChange={(e) => change({ eqPreset: sanitizeEqPreset(e.target.value) })}>
          {EQ_PRESET_IDS.map((id) => (
            <option key={id} value={id}>
              {PRESET_LABEL[id]()}
            </option>
          ))}
        </select>
      </div>
      <div className="flex justify-between gap-1 sm:gap-3" role="group" aria-label={t('Equalizer bands')}>
        {EQ_BANDS.map((hz, i) => (
          <div key={hz} className="flex min-w-0 flex-1 flex-col items-center gap-1">
            <input
              type="range"
              min={-EQ_RANGE}
              max={EQ_RANGE}
              step={0.5}
              value={gains[i] ?? 0}
              aria-label={t('Gain at {frequency}', { frequency: bandName(hz) })}
              aria-valuetext={`${gains[i] ?? 0} dB`}
              style={{ writingMode: 'vertical-lr', direction: 'rtl', height: '7rem' }}
              className="w-6 cursor-pointer accent-[var(--color-accent)]"
              onChange={(e) => {
                const next = [...gains]
                next[i] = Number(e.target.value)
                change({ eqPreset: 'custom', eqCustom: next })
              }}
            />
            <span className="text-[10px] text-neutral-500">{bandName(hz)}</span>
          </div>
        ))}
      </div>
      <p className="-mt-2 text-xs text-neutral-500">
        {t('Shapes the sound of the music. To do it, the page must be allowed to read the audio from your server, as the visualizer does.')}
      </p>
      <Toggle
        label={t('Even out the volume of songs')}
        hint={t('Songs that the server has measured are turned down so they sound about as loud as each other. They are never made louder.')}
        checked={player.volumeLeveling}
        onChange={(volumeLeveling) => change({ volumeLeveling })}
      />
    </>
  )
}
