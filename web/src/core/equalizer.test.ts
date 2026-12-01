import { describe, expect, it } from 'vitest'
import { EQ_BANDS, EQ_PRESET_IDS, EQ_RANGE, dbToFactor, eqGainsFor, eqPreampDb, isFlatEq, levelingFactor, sanitizeEqGains, sanitizeEqPreset } from './equalizer'

describe('presets', () => {
  it('every preset has one gain per band, inside the range', () => {
    for (const id of EQ_PRESET_IDS.filter((p) => p !== 'custom')) {
      const gains = eqGainsFor(id, [])
      expect(gains).toHaveLength(EQ_BANDS.length)
      for (const g of gains) expect(Math.abs(g)).toBeLessThanOrEqual(EQ_RANGE)
    }
  })
  it('flat moves nothing and the others do', () => {
    expect(isFlatEq(eqGainsFor('flat', []))).toBe(true)
    expect(isFlatEq(eqGainsFor('bass', []))).toBe(false)
  })
  it('custom is what the viewer set, cleaned up', () => {
    expect(eqGainsFor('custom', [1, 2, 3, 4, 5, 6, 7, 8, 9, 10])).toEqual([1, 2, 3, 4, 5, 6, 7, 8, 9, 10])
    expect(eqGainsFor('custom', [1, 2])).toEqual(eqGainsFor('flat', []))
  })
})

describe('sanitizeEqGains', () => {
  it('keeps values in range and to half a decibel, and treats junk as zero', () => {
    const g = sanitizeEqGains([99, -99, 1.26, 'x', NaN, Infinity, 0, 0, 0, 0])
    expect(g).toEqual([12, -12, 1.5, 0, 0, 0, 0, 0, 0, 0])
  })
  it('is flat for anything that is not a list of ten', () => {
    for (const v of [undefined, null, 'x', [], [1, 2, 3], {}]) expect(isFlatEq(sanitizeEqGains(v))).toBe(true)
  })
  it('knows a preset id or falls back to flat', () => {
    expect(sanitizeEqPreset('rock')).toBe('rock')
    expect(sanitizeEqPreset('nope')).toBe('flat')
    expect(sanitizeEqPreset(7)).toBe('flat')
  })
})

describe('eqPreampDb', () => {
  it('lowers the sound by the biggest boost, so it cannot clip', () => {
    expect(eqPreampDb([0, 3, 6, -2])).toBe(-6)
  })
  it('does nothing when no band is raised', () => {
    expect(eqPreampDb([0, -3, -6])).toBe(0)
    expect(eqPreampDb(eqGainsFor('flat', []))).toBe(0)
  })
})

describe('levelingFactor', () => {
  it('is untouched when off or when the server measured nothing', () => {
    expect(levelingFactor(-6, false)).toBe(1)
    expect(levelingFactor(undefined, true)).toBe(1)
    expect(levelingFactor(null, true)).toBe(1)
    expect(levelingFactor(NaN, true)).toBe(1)
  })
  it('lowers a loud song by the measured amount', () => {
    expect(levelingFactor(-6, true)).toBeCloseTo(dbToFactor(-6), 5)
    expect(levelingFactor(-6, true)).toBeCloseTo(0.501, 2)
  })
  it('never raises a quiet song and never lowers below a twentieth', () => {
    expect(levelingFactor(8, true)).toBe(1)
    expect(levelingFactor(-80, true)).toBe(0.05)
  })
})
