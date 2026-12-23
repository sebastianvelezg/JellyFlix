import { useCallback } from 'react'
import { getRandomTitles, posterUrl, type Session } from '../../core'
import { Img } from '../Img'
import { useAsync } from '../useAsync'

/** How each of the three posters lies: the one in the middle on top, straight and a little bigger, the others leaning out behind it. */
const PLACES = ['-translate-x-[62%] rotate-[-9deg] scale-90', 'z-10', 'translate-x-[62%] rotate-[9deg] scale-90']

/** Three posters of the library, fanned out like a hand of cards: the picture of Match. Decorative, and nothing at all without posters. */
export function PosterFan({ session, className = '' }: { session: Session; className?: string }) {
  const load = useCallback(() => getRandomTitles(session, 'movie', { limit: 6 }), [session])
  const { state } = useAsync(load)
  const posters = state.status === 'ready' ? state.data.filter((m) => m.imageTag).slice(0, 3) : []
  if (posters.length < 3) return null
  return (
    <div aria-hidden="true" className={`flex items-center justify-center ${className}`}>
      <div className="relative aspect-[2/3] h-full">
        {posters.map((m, i) => (
          <div key={m.id} className={`absolute inset-0 overflow-hidden rounded-xl bg-[var(--color-surface-3)] shadow-[0_14px_34px_-14px_rgba(0,0,0,0.9)] ring-1 ring-white/10 ${PLACES[i]}`}>
            <Img session={session} src={posterUrl(session.serverUrl, m, 300)} className="h-full w-full object-cover" fallback={null} />
          </div>
        ))}
      </div>
    </div>
  )
}
