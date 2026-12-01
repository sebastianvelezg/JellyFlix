import { useCallback } from 'react'
import { listChannels } from '../../../core/modules'
import { t } from '../../../i18n'
import { Row } from '../../Row'
import { useAsync } from '../../useAsync'
import { useModules } from '../ModulesProvider'
import { ChannelLogo } from './ChannelBits'

function Channels({ onWatch }: { onWatch: (id: string) => void }) {
  const { state } = useModules()
  const client = state.status === 'ready' ? state.client : null
  const load = useCallback(() => (client ? listChannels(client) : Promise.reject(new Error('No container.'))), [client])
  const found = useAsync(load)
  if (found.state.status !== 'ready') return null
  // Only what is on the air now: a channel with nothing scheduled has nothing to tune in to.
  const live = found.state.data.filter((c) => c.enabled && c.now).sort((a, b) => Number(!!b.favorite) - Number(!!a.favorite) || a.number - b.number).slice(0, 14)
  if (live.length === 0) return null
  return (
    <Row title={t('Now on Retro TV')}>
      {live.map((c) => (
        <button
          key={c.id}
          type="button"
          onClick={() => onWatch(c.id)}
          aria-label={t('Watch {name}', { name: c.name })}
          className="glass flex w-56 shrink-0 snap-start items-center gap-3 rounded-2xl p-3 text-left transition hover:ring-2 hover:ring-[var(--color-accent)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white/70"
        >
          <ChannelLogo channel={c} className="h-12 w-12 text-xl" />
          <span className="min-w-0">
            <span className="block truncate text-sm font-semibold text-white">{c.name}</span>
            <span className="block truncate text-xs text-neutral-300">{c.now?.title}</span>
          </span>
        </button>
      ))}
    </Row>
  )
}

/**
 * A row of Home with the retro TV channels that are on the air now, each a button that tunes in. Nothing is drawn (and nothing is asked)
 * without a modules container whose channels module is ready.
 */
export function NowOnTvRow({ onWatch }: { onWatch: (id: string) => void }) {
  const { state } = useModules()
  if (state.status !== 'ready' || !state.manifest.modules.some((m) => m.id === 'channels' && m.state === 'ready')) return null
  return <Channels onWatch={onWatch} />
}
