import type { Router } from '../../http/router.ts'
import type { HealthService } from './service.ts'

export function registerHealthRoutes(router: Router, service: HealthService): void {
  // Reading the whole library is for the people who look after it.
  router.get('/v1/library-health', 'admin', (ctx) => service.scan(ctx.user!, (ctx.query.get('language') ?? 'eng').trim().slice(0, 3)))
}
