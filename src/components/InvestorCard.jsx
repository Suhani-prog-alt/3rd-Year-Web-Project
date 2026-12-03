import { ArrowUpRight, Sparkles } from 'lucide-react'

export default function InvestorCard({ investor, onSelect, selected = false, compact = false }) {
  return <button className={`investor-card ${selected ? 'selected' : ''} ${compact ? 'compact' : ''}`} onClick={() => onSelect?.(investor)}>
    <div className="investor-card-top"><div className={`investor-avatar ${investor.color}`}>{investor.initials}</div><span className="investor-status"><i/> AI INVESTOR</span></div>
    <div className="investor-name-row"><div><h3>{investor.name}</h3><p>{investor.role}</p></div><ArrowUpRight size={17} className="muted"/></div>
    {!compact && <><div className="investor-focus"><Sparkles size={13}/>{investor.focus}</div><div className="investor-card-footer"><span>Typical ticket</span><strong>{investor.investment}</strong></div></>}
  </button>
}
