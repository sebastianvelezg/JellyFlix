import { HttpError, type Router } from '../../http/router.ts'
import type { WrappedService } from './service.ts'

export function registerWrappedRoutes(router: Router, service: WrappedService): void {
  router.get('/v1/wrapped', 'user', (ctx) => {
    const period = (ctx.query.get('period') ?? '').trim()
    if (!period) throw new HttpError(400, 'Say which year (2026) or month (2026-11).')
    const scope = ctx.query.get('scope') ?? 'me'
    if (scope !== 'me' && scope !== 'household') throw new HttpError(400, 'The scope must be me or household.')
    return service.get(ctx.user!, period, scope)
  })
}
