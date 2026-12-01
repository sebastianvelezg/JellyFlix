import { HttpError } from './router.ts'

const MAX_PEOPLE = 500

/** A count of calls per person in a window of time; the oldest calls are forgotten as time passes. */
export function limiter(config: { count: number; windowMs: number }, now: () => number): (who: string) => void {
  const seen = new Map<string, number[]>()
  return (who) => {
    const t = now()
    const recent = (seen.get(who) ?? []).filter((at) => t - at < config.windowMs)
    if (recent.length >= config.count) throw new HttpError(429, 'Slow down a little and try again in a minute.')
    recent.push(t)
    seen.delete(who)
    while (seen.size >= MAX_PEOPLE) seen.delete(seen.keys().next().value as string)
    seen.set(who, recent)
  }
}
