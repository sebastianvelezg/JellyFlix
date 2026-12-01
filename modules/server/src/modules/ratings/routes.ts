import { HttpError, type Router } from '../../http/router.ts'
import type { RatingsService } from './service.ts'

export function registerRatingsRoutes(router: Router, service: RatingsService): void {
  router.get('/v1/ratings/:type/:id', 'user', (ctx) => {
    const type = ctx.params.type
    if (type !== 'movie' && type !== 'tv') throw new HttpError(400, 'The kind of title must be movie or tv.')
    const raw = ctx.params.id ?? ''
    if (!/^\d{1,9}$/.test(raw) || Number(raw) < 1) throw new HttpError(400, 'That is not a title number.')
    return service.get(ctx.user!, type, Number(raw))
  })
}
