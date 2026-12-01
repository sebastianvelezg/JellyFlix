import { describe, expect, it } from 'vitest'
import { fontAttachments, isStyledCodec } from './playback'
import { drawsWithOwnStyle } from './subtitles'

describe('isStyledCodec', () => {
  it('knows the SubStation Alpha codecs, in any case', () => {
    expect(isStyledCodec('ass')).toBe(true)
    expect(isStyledCodec('SSA')).toBe(true)
  })
  it('does not take plain formats for styled ones', () => {
    for (const codec of ['subrip', 'srt', 'webvtt', 'pgssub', '', null, undefined]) expect(isStyledCodec(codec)).toBe(false)
  })
})

describe('fontAttachments', () => {
  it('lists the fonts of a file by name or type, in order, and leaves other attachments out', () => {
    const found = fontAttachments({
      MediaAttachments: [
        { Index: 3, FileName: 'cover.jpg', MimeType: 'image/jpeg' },
        { Index: 4, FileName: 'Arial.TTF', MimeType: null },
        { Index: 5, FileName: 'x.bin', MimeType: 'application/x-truetype-font' },
        { Index: 6, FileName: 'Noto.woff2' },
        { FileName: 'no-index.ttf' },
      ],
    })
    expect(found).toEqual([
      { index: 4, fileName: 'Arial.TTF' },
      { index: 5, fileName: 'x.bin' },
      { index: 6, fileName: 'Noto.woff2' },
    ])
  })
  it('copes with a file that has no attachments', () => {
    expect(fontAttachments({})).toEqual([])
    expect(fontAttachments({ MediaAttachments: null })).toEqual([])
  })
  it('stops at a reasonable number of fonts', () => {
    const many = Array.from({ length: 100 }, (_, i) => ({ Index: i, FileName: `f${i}.ttf` }))
    expect(fontAttachments({ MediaAttachments: many })).toHaveLength(40)
  })
})

describe('drawsWithOwnStyle', () => {
  const ok = { keepStyle: true, supported: true, failed: false }
  it('draws a styled track with its own style when everything allows it', () => {
    expect(drawsWithOwnStyle({ styled: true }, ok)).toBe(true)
  })
  it('does not for a plain track', () => {
    expect(drawsWithOwnStyle({}, ok)).toBe(false)
    expect(drawsWithOwnStyle(undefined, ok)).toBe(false)
  })
  it('does not when the viewer wants their own style, the browser cannot, or it already failed', () => {
    expect(drawsWithOwnStyle({ styled: true }, { ...ok, keepStyle: false })).toBe(false)
    expect(drawsWithOwnStyle({ styled: true }, { ...ok, supported: false })).toBe(false)
    expect(drawsWithOwnStyle({ styled: true }, { ...ok, failed: true })).toBe(false)
  })
})
