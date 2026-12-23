import { ArrowDown, ArrowUp } from 'lucide-react'
import { Navigate, NavLink, useParams } from 'react-router'
import { AttentionList } from '@/components/insights/AttentionList'
import { RolePayView } from '@/components/insights/RolePayView'
import { api } from '@/lib/api'
import { date, money, timeSince } from '@/lib/format'
import type { PayOutlier, UnchangedPay } from '@/lib/types'

const VIEWS = [
  { path: '/insights', label: 'Pay by role' },
  { path: '/insights/peers', label: 'Far from peers' },
  { path: '/insights/unchanged', label: 'No recent change' },
]

/** Answers to what is usual, who is paid differently, and who has been waiting. */
export function Insights() {
  const { view } = useParams()
  return (
    <div className="grid grid-cols-1 gap-5">
      <h1 className="text-2xl font-semibold">Insights</h1>
      <nav aria-label="Insights" 
        aria-label="Insights"
        className="flex gap-1 overflow-x-auto border-b [scrollbar-width:none] max-md:justify-between max-md:gap-0"
      >
        {VIEWS.map(({ path, label }) => (
          <NavLink
            key={path}
            to={path}
            end
            className={({ isActive }) =>
              `shrink-0 border-b-2 px-3 py-2.5 max-md:px-2 text-sm font-medium outline-none focus-visible:bg-muted ${
                isActive
                  ? 'border-primary text-primary'
                  : 'border-transparent text-muted-foreground hover:text-foreground'
              }`
            }
          >
            {label}
          </NavLink>
        ))}
      </nav>
      {view === undefined && <RolePayView />}
      {view === 'peers' && <FarFromPeers />}
      {view === 'unchanged' && <NoRecentChange />}
      {view !== undefined && view !== 'peers' && view !== 'unchanged' && <Navigate to="/insights" replace />}
    </div>
  )
}

function FarFromPeers() {
  return (
    <AttentionList<PayOutlier>
      name="outliers"
      label="People paid far from their peers"
      explanation="People paid more than 20% above or below the median of their peers: the same job title and level in the same country. Groups of fewer than 5 are left out. There can be a good reason, so treat this as a list to check."
      empty="Everyone is paid within 20% of their peers."
      load={api.outliers}
      filter={{
        name: 'position',
        label: 'Compared with peers',
        all: 'Above or below',
        options: [
          { value: 'BELOW', label: 'Paid below peers' },
          { value: 'ABOVE', label: 'Paid above peers' },
        ],
      }}
      columns={[
        {
          header: 'Peer median',
          cell: (person) => (
            <>
              {money(Math.round(person.peerMedian), person.currency)}
              <span className="block text-xs text-muted-foreground">{person.peers} people</span>
            </>
          ),
          className: 'text-right tabular-nums',
        },
        {
          header: 'Difference',
          cell: (person) => <Difference percent={person.differencePercent} />,
          className: 'text-right',
        },
      ]}
      highlight={(person) => <Difference percent={person.differencePercent} />}
    />
  )
}

function NoRecentChange() {
  return (
    <AttentionList<UnchangedPay>
      name="unchanged"
      label="People with no recent salary change"
      explanation="People whose salary has stayed the same for 18 months or more, longest first. A scheduled raise counts once its day arrives."
      empty="Everyone has had a salary change in the last 18 months."
      load={api.unchangedPay}
      columns={[
        { header: 'Since', cell: (person) => date(person.unchangedSince), className: 'max-lg:hidden' },
        {
          header: 'Unchanged for',
          cell: (person) => timeSince(person.unchangedSince),
          className: 'text-right font-medium',
        },
      ]}
      highlight={(person) => `for ${timeSince(person.unchangedSince)}`}
    />
  )
}

/** Not coloured as good or bad: either side may be fine, or need a look. */
function Difference({ percent }: { percent: number }) {
  const Icon = percent < 0 ? ArrowDown : ArrowUp
  return (
    <span className="inline-flex items-center gap-1 font-medium whitespace-nowrap tabular-nums">
      <Icon aria-hidden className="size-3.5" />
      {Math.abs(percent).toFixed(1)}% {percent < 0 ? 'below' : 'above'}
    </span>
  )
}
