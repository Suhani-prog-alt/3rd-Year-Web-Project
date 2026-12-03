import { useLocation, useNavigate } from 'react-router-dom'
import Sidebar from './Sidebar'
import Topbar from './Topbar'

const titles = {
  '/founder': 'Founder dashboard', '/upload': 'Pitch workspace', '/arena': 'Negotiation arena',
  '/audience': 'Audience stage', '/host': 'Host control room', '/scorecard': 'Final scorecard',
  '/history': 'Deal history'
}

export default function Layout({ children, role, setRole }) {
  const location = useLocation()
  const navigate = useNavigate()
  const title = titles[location.pathname] || 'Workspace'
  return <div className="app-shell">
    <Sidebar role={role} onLogout={() => navigate('/')} />
    <main className="main-area">
      <Topbar title={title} eyebrow={role.toUpperCase() + ' WORKSPACE'} />
      <div className="page-content">{children}</div>
    </main>
  </div>
}
