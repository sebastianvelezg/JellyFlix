/**
 * The music equalizer and the volume leveling, as plain numbers (no audio here): the centre of each band, the presets, how a
 * set of gains is kept in range, how much to lower the whole sound so a boosted band cannot clip, and how much to lower a song
 * whose loudness the server has measured. The browser's audio graph and the TV's effects both take their values from here.
 */

/** The centre frequency of each band, in hertz. */
export const EQ_BANDS = [31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000] as const
/** How far a band can be moved, in decibels, either way. */
export const EQ_RANGE = 12

export const EQ_PRESET_IDS = ['flat', 'bass', 'treble', 'vocal', 'rock', 'classical', 'loudness', 'custom'] as const
export type EqPresetId = (typeof EQ_PRESET_IDS)[number]

const PRESETS: Record<Exclude<EqPresetId, 'custom'>, readonly number[]> = {
  flat: [0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
  bass: [6, 5, 4, 2, 0, 0, 0, 0, 0, 0],
  treble: [0, 0, 0, 0, 0, 1, 2, 4, 5, 6],
  vocal: [-2, -2, -1, 1, 3, 4, 3, 1, 0, -1],
  rock: [5, 4, 2, 0, -1, -1, 1, 3, 4, 5],
  classical: [0, 0, 0, 0, 0, 0, -2, -2, -2, -4],
  loudness: [5, 3, 0, 0, -1, 0, 0, 1, 3, 4],
}

export const FLAT_GAINS: readonly number[] = PRESETS.flat

/** A list of ten gains from anything stored: each one a number kept in range and to the nearest half decibel; flat when it is not a list of ten. */
export function sanitizeEqGains(value: unknown): number[] {
  if (!Array.isArray(value) || value.length !== EQ_BANDS.length) return [...FLAT_GAINS]
  return value.map((v) => {
    const n = typeof v === 'number' && Number.isFinite(v) ? v : 0
    return Math.round(Math.min(EQ_RANGE, Math.max(-EQ_RANGE, n)) * 2) / 2
  })
}

/** A preset id from anything stored (flat when it is not one). */
export function sanitizeEqPreset(value: unknown): EqPresetId {
  return (EQ_PRESET_IDS as readonly unknown[]).includes(value) ? (value as EqPresetId) : 'flat'
}

/** The ten gains of a preset; for `custom`, the ones the viewer set. */
export function eqGainsFor(preset: EqPresetId, custom: readonly number[]): number[] {
  return preset === 'custom' ? sanitizeEqGains(custom) : [...PRESETS[preset]]
}

/** No band is moved: the sound needs no processing. */
export function isFlatEq(gains: readonly number[]): boolean {
  return gains.every((g) => g === 0)
}

/**
 * How much to lower the whole sound (in decibels, zero or negative) so that the loudest boost cannot push it past the top and
 * crackle. A preset that only lowers bands needs none.
 */
export function eqPreampDb(gains: readonly number[]): number {
  const boost = Math.max(0, ...gains)
  return boost === 0 ? 0 : -boost
}

/** Decibels to the number the sound is multiplied by. */
export function dbToFactor(db: number): number {
  return 10 ** (db / 20)
}

/**
 * What a song's volume is multiplied by so songs sound about as loud as each other: the server measures each one and says how
 * many decibels it needs (`NormalizationGain`, mostly a negative number). Only lowering is done, never raising, because
 * the volume of an audio element cannot go above full without the browser's audio graph, and a boost could crackle. Off, unknown
 * and nonsense values leave the song as it is; it is never lowered below a twentieth.
 */
export function levelingFactor(gainDb: number | null | undefined, on: boolean): number {
  if (!on || typeof gainDb !== 'number' || !Number.isFinite(gainDb)) return 1
  return Math.min(1, Math.max(0.05, dbToFactor(gainDb)))
}
