import { describe, expect, it } from 'vitest'
import { DEFAULT_HOME_LAYOUT, HOME_ROW_IDS, MAX_PINNED_COLLECTIONS, isDefaultHomeLayout, isPinned, isRowVisible, moveRow, togglePinned, sanitizeHomeLayout, toggleRow, visibleRows } from './homeLayout'

describe('home layout', () => {
  it('starts with every row, in the original order', () => {
    expect(visibleRows(DEFAULT_HOME_LAYOUT)).toEqual([...HOME_ROW_IDS])
    expect(DEFAULT_HOME_LAYOUT.banner).toBe(true)
    expect(isDefaultHomeLayout(DEFAULT_HOME_LAYOUT)).toBe(true)
  })

  it('hides and shows a row without moving it', () => {
    const hidden = toggleRow(DEFAULT_HOME_LAYOUT, 'newAnime')
    expect(isRowVisible(hidden, 'newAnime')).toBe(false)
    expect(visibleRows(hidden)).not.toContain('newAnime')
    expect(hidden.order).toEqual(DEFAULT_HOME_LAYOUT.order)
    expect(isDefaultHomeLayout(hidden)).toBe(false)
    expect(toggleRow(hidden, 'newAnime')).toEqual(DEFAULT_HOME_LAYOUT)
  })

  it('moves a row up and down, and stops at the ends', () => {
    const down = moveRow(DEFAULT_HOME_LAYOUT, 'discover', 1)
    expect(down.order.slice(0, 2)).toEqual(['continue', 'discover'])
    expect(moveRow(down, 'discover', -1)).toEqual(DEFAULT_HOME_LAYOUT)
    expect(moveRow(DEFAULT_HOME_LAYOUT, 'discover', -1)).toBe(DEFAULT_HOME_LAYOUT)
    expect(moveRow(DEFAULT_HOME_LAYOUT, 'music', 1)).toBe(DEFAULT_HOME_LAYOUT)
  })

  it('keeps a hidden row hidden when it, or the row next to it, is moved', () => {
    const layout = toggleRow(DEFAULT_HOME_LAYOUT, 'continue')
    const moved = moveRow(layout, 'discover', 1)
    expect(moved.order.slice(0, 2)).toEqual(['continue', 'discover'])
    expect(moved.hidden).toEqual(['continue'])
    expect(visibleRows(moved)).not.toContain('continue')
    expect(visibleRows(moveRow(moved, 'continue', 1))[0]).toBe('discover')
  })

  it('cleans up what was saved', () => {
    expect(sanitizeHomeLayout(null)).toEqual(DEFAULT_HOME_LAYOUT)
    expect(sanitizeHomeLayout('nonsense')).toEqual(DEFAULT_HOME_LAYOUT)
    const messy = sanitizeHomeLayout({ banner: false, order: ['music', 'nope', 'music', 'continue'], hidden: ['newSeries', 'newSeries', 'x', 4] })
    expect(messy.banner).toBe(false)
    expect(messy.order.slice(0, 2)).toEqual(['music', 'continue'])
    expect(new Set(messy.order).size).toBe(HOME_ROW_IDS.length)
    expect(messy.order).toHaveLength(HOME_ROW_IDS.length)
    expect(messy.hidden).toEqual(['newSeries'])
  })

  const ids = Array.from({ length: 9 }, (_, i) => `0123456789abcdef0123456789abcde${i}`)

  it('pins and unpins a collection, up to the limit', () => {
    let layout = DEFAULT_HOME_LAYOUT
    for (const id of ids) layout = togglePinned(layout, id)
    expect(layout.pinned).toEqual(ids.slice(0, MAX_PINNED_COLLECTIONS))
    expect(isPinned(layout, ids[0]!)).toBe(true)
    expect(isPinned(layout, ids[8]!)).toBe(false)
    const less = togglePinned(layout, ids[0]!)
    expect(less.pinned).toEqual(ids.slice(1, MAX_PINNED_COLLECTIONS))
    // With a place free again, another can be pinned; it goes last.
    expect(togglePinned(less, ids[8]!).pinned.at(-1)).toBe(ids[8])
    expect(isDefaultHomeLayout(layout)).toBe(false)
    expect(isDefaultHomeLayout({ ...DEFAULT_HOME_LAYOUT, mergeContinue: true })).toBe(false)
  })

  it('does not pin something that is not an item id', () => {
    expect(togglePinned(DEFAULT_HOME_LAYOUT, 'not an id')).toBe(DEFAULT_HOME_LAYOUT)
  })

  it('keeps only real ids, once each, and a true merge flag, from what was saved', () => {
    const saved = sanitizeHomeLayout({ pinned: [ids[0], ids[0], 'x', 4, '../etc', ids[1]], mergeContinue: 'yes' })
    expect(saved.pinned).toEqual([ids[0], ids[1]])
    expect(saved.mergeContinue).toBe(false)
    expect(sanitizeHomeLayout({ mergeContinue: true }).mergeContinue).toBe(true)
    expect(sanitizeHomeLayout({ pinned: ids }).pinned).toHaveLength(MAX_PINNED_COLLECTIONS)
  })

  it('puts the pinned collections after the collections row, and adds that row to an older copy', () => {
    expect(DEFAULT_HOME_LAYOUT.order.indexOf('pinned')).toBe(DEFAULT_HOME_LAYOUT.order.indexOf('collections') + 1)
    expect(sanitizeHomeLayout({ order: ['music'] }).order).toContain('pinned')
  })

  it('adds rows that an older copy did not know about at the end', () => {
    const old = sanitizeHomeLayout({ order: ['music', 'discover'] })
    expect(old.order.slice(0, 2)).toEqual(['music', 'discover'])
    expect(old.order).toHaveLength(HOME_ROW_IDS.length)
  })
})
