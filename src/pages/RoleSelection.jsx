import { useNavigate } from 'react-router-dom'
import { ArrowLeft, ArrowRight, Building2, Clapperboard, Mic2, Users, ShieldCheck, Sparkles } from 'lucide-react'
import Logo from '../components/Logo'

const roles = [
  { id: 'Founder', title: 'I’m a Founder', desc: 'Present your startup, answer investor questions and negotiate your best deal.', icon: Building2, tag: 'CREATE A PITCH', color: 'violet', route: '/founder' },
  { id: 'Host', title: 'I’m the Host', desc: 'Run the show, manage speaking turns and keep the negotiation on track.', icon: Mic2, tag: 'RUN THE SESSION', color: 'blue', route: '/host' },
  { id: 'Audience', title: 'I’m the Audience', desc: 'Watch the pitch unfold, vote on offers and share moderated feedback.', icon: Users, tag: 'WATCH & VOTE', color: 'green', route: '/audience' },
  { id: 'Admin', title: 'I’m an Admin', desc: 'Oversee the arena, review sessions and monitor deal outcomes.', icon: ShieldCheck, tag: 'MANAGE ARENA', color: 'amber', route: '/host' }
]

export default function RoleSelection({ setRole }) {
  const navigate = useNavigate()
  return <div className="role-page"><nav className="role-nav"><button className="back-link" onClick={() => navigate('/')}><ArrowLeft size={16}/> Back to home</button><Logo/></nav><div className="role-content"><div className="section-kicker"><Sparkles size={13}/> WELCOME TO THE ARENA</div><h1>First, choose your<br/><span>seat at the table.</span></h1><p>Every great pitch has a story, a room and a point of view. Where will you play your part?</p><div className="role-grid">{roles.map(({ id, title, desc, icon: Icon, tag, color, route })=><button className="role-card" key={id} onClick={() => { setRole(id); localStorage.setItem('pia-role', id); navigate(route) }}><div className={`role-icon ${color}`}><Icon size={22}/></div><div className="role-tag">{tag}</div><h3>{title}</h3><p>{desc}</p><div className="role-card-bottom"><span>Continue as {id.toLowerCase()}</span><span className="circle-arrow"><ArrowRight size={16}/></span></div></button>)}</div><div className="role-note"><ShieldCheck size={15}/> This is an educational simulation. All investors and offers are AI-generated demo personas.</div></div></div>
}
