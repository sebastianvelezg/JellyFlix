import { describe, expect, it, vi } from 'vitest'
import type { ModulesClient } from './client'
import { getLibraryHealth, isScanning } from './health'

describe('the library health call', () => {
  it('asks for the language of the app', async () => {
    const get = vi.fn<(path: string) => Promise<unknown>>(async () => ({ scanning: true, scanned: 0 }))
    await getLibraryHealth({ baseUrl: 'http://m.test', get } as unknown as ModulesClient, 'es')
    expect(get).toHaveBeenCalledWith('/v1/library-health?language=es')
  })

  it('tells a scan that is still running from a result', () => {
    expect(isScanning({ scanning: true, scanned: 40 })).toBe(true)
    expect(isScanning({ generatedAt: 1, scanned: 40, truncated: false, language: 'eng', checks: [] })).toBe(false)
  })
})
