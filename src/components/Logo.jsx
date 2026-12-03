import { Sparkles } from 'lucide-react'

export default function Logo({ compact = false }) {
  return <div className="brand-lockup">
    <div className="brand-mark"><Sparkles size={19} strokeWidth={2.4} /></div>
    {!compact && <div className="brand-name">pitch<span>arena</span><small>AI INVESTOR SIMULATION</small></div>}
  </div>
}
