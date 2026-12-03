import { NavLink, useNavigate } from 'react-router-dom'
import { LayoutDashboard, FileUp, Radio, Users, BarChart3, History, Settings, LogOut, ChevronLeft, Presentation, ShieldCheck, Mic2 } from 'lucide-react'
import Logo from './Logo'

const founderLinks = [
  { to: '/founder', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/upload', label: 'Pitch workspace', icon: FileUp },
  { to: '/arena', label: 'Negotiation arena', icon: Radio },
  { to: '/audience', label: 'Audience stage', icon: Users },
  { to: '/scorecard', label: 'Scorecard', icon: BarChart3 },
  { to: '/history', label: 'Deal history', icon: History }
]

export default function Sidebar({ role = 'Founder', onLogout }) {
  const navigate = useNavigate()
  const links = role === 'Host'
    ? [{ to: '/host', label: 'Control room', icon: ShieldCheck }, { to: '/arena', label: 'Live arena', icon: Radio }, { to: '/audience', label: 'Audience stage', icon: Users }, { to: '/history', label: 'Session history', icon: History }]
    : role === 'Audience'
      ? [{ to: '/audience', label: 'Audience stage', icon: Users }, { to: '/arena', label: 'Live arena', icon: Radio }]
      : founderLinks

  return <aside className="sidebar">
    <div className="sidebar-top"><Logo /></div>
    <div className="workspace-switch"><div className="workspace-avatar">N</div><div><strong>Northstar Health</strong><span>Demo workspace</span></div><ChevronLeft size={15} className="muted rotate-180" /></div>
    <div className="nav-label">WORKSPACE</div>
    <nav className="side-nav">
      {links.map(({ to, label, icon: Icon, end }) => <NavLink key={to} to={to} end={end} className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}><Icon size={17} /><span>{label}</span>{label === 'Negotiation arena' && <i className="live-dot" />}</NavLink>)}
    </nav>
    <div className="sidebar-bottom">
      <div className="help-card"><div className="help-icon"><Mic2 size={16}/></div><strong>Ready for the spotlight?</strong><p>Your next big deal starts with a great pitch.</p><button onClick={() => navigate('/upload')}>Prepare pitch <span>↗</span></button></div>
      <button className="nav-item settings-link" onClick={() => navigate('/roles')}><Settings size={17}/><span>Switch role</span></button>
      <button className="nav-item settings-link" onClick={onLogout}><LogOut size={17}/><span>Sign out</span></button>
      <div className="user-mini"><div className="avatar avatar-small">PG</div><div><strong>Parth Gupta</strong><span>{role} account</span></div><span className="online-indicator"/></div>
    </div>
  </aside>
}
