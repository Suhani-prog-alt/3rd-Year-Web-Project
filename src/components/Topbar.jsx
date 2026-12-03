import { Bell, Search, ChevronDown, Command } from 'lucide-react'

export default function Topbar({ title, eyebrow = 'WORKSPACE' }) {
  return <header className="topbar">
    <div><div className="eyebrow">{eyebrow}</div><h1>{title}</h1></div>
    <div className="topbar-actions">
      <button className="icon-button search-shortcut" aria-label="Search"><Search size={17}/><span>Search</span><kbd><Command size={10}/> K</kbd></button>
      <button className="icon-button notification-button" aria-label="Notifications"><Bell size={18}/><i/></button>
      <div className="topbar-profile"><div className="avatar avatar-small">PG</div><span>Parth</span><ChevronDown size={14}/></div>
    </div>
  </header>
}
