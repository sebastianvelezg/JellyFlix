import { afterEach, describe, expect, it } from 'vitest'
import { buildReport, cleanMessage, clearRecordedErrors, recentErrors, recordError } from './diagnostics'

afterEach(() => clearRecordedErrors())

describe('cleanMessage', () => {
  it('takes the query and the hash off an address', () => {
    expect(cleanMessage('Failed to fetch https://jelly.example.com:8920/Videos/abc/stream?api_key=SECRET&Static=true#x')).toBe('Failed to fetch https://<server>/Videos/abc/stream')
  })
  it('hides a token in any of its shapes', () => {
    expect(cleanMessage('request with api_key=SECRET failed')).toBe('request with api_key=*** failed')
    expect(cleanMessage('{"AccessToken":"abc123"}')).not.toContain('abc123')
    expect(cleanMessage('Authorization: MediaBrowser Client="x", Token="SECRET"')).not.toContain('SECRET')
    expect(cleanMessage('Bearer abc.def-ghi')).toBe('Bearer ***')
  })
  it('puts it on one line and cuts it', () => {
    expect(cleanMessage('a\n  b\t c')).toBe('a b c')
    expect(cleanMessage('x'.repeat(1000))).toHaveLength(300)
  })
})

describe('the errors kept', () => {
  it('keeps the latest twenty, oldest forgotten first', () => {
    for (let i = 0; i < 25; i += 1) recordError('error', `problem ${i}`, i)
    expect(recentErrors()).toHaveLength(20)
    expect(recentErrors()[0]?.message).toBe('problem 5')
    expect(recentErrors().at(-1)?.message).toBe('problem 24')
  })
  it('takes an Error or any other thing, and ignores an empty one', () => {
    recordError('promise', new TypeError('boom'))
    recordError('promise', undefined)
    recordError('error', '')
    expect(recentErrors().map((e) => e.message)).toEqual(['TypeError: boom', 'undefined'])
  })
})

describe('buildReport', () => {
  const base = {
    appVersion: '2.1.0',
    language: 'es',
    userAgent: 'Mozilla/5.0 test',
    screen: '1920x1080 @1x',
    online: true,
    installed: false,
    serviceWorker: true,
    server: 'Jellyfin Server 12.2.0',
    settings: { gapless: true, eqPreset: 'flat', maxBitrateMbps: 0 },
    errors: [],
    now: Date.UTC(2026, 10, 26, 12, 0, 0),
  }
  it('says what the person needs to say, and that nothing is sent', () => {
    const text = buildReport(base)
    expect(text).toContain('Jellyflix Web 2.1.0')
    expect(text).toContain('Server: Jellyfin Server 12.2.0')
    expect(text).toContain('  eqPreset: flat')
    expect(text).toContain('Errors since the page was opened: none')
    expect(text).toContain('Nothing in this report leaves this device')
    expect(text).toContain('2026-11-26T12:00:00.000Z')
  })
  it('lists the errors, newest last', () => {
    const text = buildReport({ ...base, errors: [{ at: Date.UTC(2026, 10, 26, 11, 59, 1), kind: 'error', message: 'first' }, { at: Date.UTC(2026, 10, 26, 11, 59, 2), kind: 'promise', message: 'second' }] })
    expect(text).toContain('(2, newest last)')
    expect(text.indexOf('first')).toBeLessThan(text.indexOf('second'))
    expect(text).toContain('11:59:01 error: first')
  })
})
