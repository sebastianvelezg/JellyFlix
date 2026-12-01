import { API_VERSION, MODULE_VERSIONS, type Manifest } from './contract'

/** The versions of the modules API this app understands. */
export const SUPPORTED_API: readonly number[] = [API_VERSION]

export class ModulesError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export type FetchLike = (url: string, init?: RequestInit) => Promise<Response>

export interface ModulesClient {
  baseUrl: string
  get<T>(path: string, timeoutMs?: number): Promise<T>
  /** `timeoutMs` is for the few operations that are slow by nature (reading a whole library to make a channel). */
  post<T>(path: string, body?: unknown, timeoutMs?: number): Promise<T>
  put<T>(path: string, body?: unknown, timeoutMs?: number): Promise<T>
  del<T>(path: string): Promise<T>
  /** A file (a picture), read with the same sign-in. */
  blob(path: string): Promise<Blob>
}

export { isTrustedModulesAddress, modulesLinkTrust, normalizeModulesUrl } from './url'

const REQUEST_TIMEOUT_MS = 15_000
/** For the operations that read many titles from Jellyfin (making or reading a channel): the container keeps working after a shorter wait. */
export const SLOW_REQUEST_TIMEOUT_MS = 120_000

/** Signs requests with the same session token Jellyfin gave this app (the container asks Jellyfin who it is). */
export function createModulesClient(baseUrl: string, token: string, fetchImpl: FetchLike = (url, init) => fetch(url, init), timeoutMs = REQUEST_TIMEOUT_MS): ModulesClient {
  async function request<T>(method: string, path: string, body?: unknown, waitMs: number = timeoutMs): Promise<T> {
    let res: Response
    try {
      res = await fetchImpl(baseUrl + path, {
        method,
        headers: { authorization: `MediaBrowser Token="${token}"`, ...(body !== undefined ? { 'content-type': 'application/json' } : {}) },
        ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
        signal: AbortSignal.timeout(waitMs),
      })
    } catch {
      throw new ModulesError(0, 'The modules container did not answer.')
    }
    if (res.status === 204) return undefined as T
    let data: unknown
    try {
      data = await res.json()
    } catch {
      data = undefined
    }
    if (!res.ok) throw new ModulesError(res.status, (data as { error?: string } | undefined)?.error ?? `The modules container answered with an error (HTTP ${res.status}).`)
    return data as T
  }
  return {
    baseUrl,
    get: (path, waitMs) => request('GET', path, undefined, waitMs),
    post: (path, body, waitMs) => request('POST', path, body ?? {}, waitMs),
    put: (path, body, waitMs) => request('PUT', path, body ?? {}, waitMs),
    del: (path) => request('DELETE', path),
    async blob(path) {
      let res: Response
      try {
        res = await fetchImpl(baseUrl + path, { headers: { authorization: `MediaBrowser Token="${token}"` }, signal: AbortSignal.timeout(timeoutMs) })
      } catch {
        throw new ModulesError(0, 'The modules container did not answer.')
      }
      if (!res.ok) throw new ModulesError(res.status, `The modules container answered with an error (HTTP ${res.status}).`)
      return res.blob()
    },
  }
}

export type ModulesGate =
  | { status: 'absent' }
  | { status: 'incompatible'; api: number; version: string }
  | { status: 'ready'; manifest: Manifest; client: ModulesClient; skew: number }

const PROBE_TIMEOUT_MS = 2500

/**
 * Finds out whether a modules container is there: one request, quickly given up on. Any failure (nothing listening, refused, an old
 * or odd answer) is simply "absent": the app then looks and behaves as if modules did not exist.
 */
export async function probeModules(baseUrl: string | null, token: string, fetchImpl?: FetchLike, nowMs: () => number = Date.now): Promise<ModulesGate> {
  if (!baseUrl) return { status: 'absent' }
  try {
    const client = createModulesClient(baseUrl, token, fetchImpl, PROBE_TIMEOUT_MS)
    const manifest = await client.get<Manifest>('/v1/manifest')
    if (typeof manifest?.api !== 'number' || !Array.isArray(manifest.modules)) return { status: 'absent' }
    if (!SUPPORTED_API.includes(manifest.api)) return { status: 'incompatible', api: manifest.api, version: String(manifest.version ?? '') }
    // A module whose answers changed past what this app understands is left out; the others keep working. (An older container sends no revision: 1.)
    const understood = manifest.modules.filter((m) => (typeof m.version === 'number' ? m.version : 1) <= (MODULE_VERSIONS[m.id] ?? 0))
    return { status: 'ready', manifest: { ...manifest, modules: understood }, client: createModulesClient(baseUrl, token, fetchImpl), skew: manifest.serverTime - Math.floor(nowMs() / 1000) }
  } catch {
    return { status: 'absent' }
  }
}
