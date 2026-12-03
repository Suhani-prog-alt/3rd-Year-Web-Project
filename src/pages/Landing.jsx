import { useNavigate } from 'react-router-dom'
import { ArrowRight, Play, Sparkles, TrendingUp, ShieldCheck, Users, Zap, CheckCircle2, Star } from 'lucide-react'
import Logo from '../components/Logo'

export default function Landing() {
  const navigate = useNavigate()
  return <div className="landing">
    <nav className="landing-nav"><Logo/><div className="landing-nav-links"><a href="#how">How it works</a><a href="#features">Platform</a><a href="#investors">Investors</a></div><button className="btn btn-outline btn-sm" onClick={() => navigate('/roles')}>Sign in <ArrowRight size={15}/></button></nav>
    <section className="hero-section">
      <div className="hero-copy"><div className="announcement"><span className="pulse-dot"/> THE FUTURE OF FUNDRAISING IS HERE <ArrowRight size={13}/></div>
        <h1>Your next big idea.<br/><span>Your next big deal.</span></h1>
        <p className="hero-description">Step into the arena. Pitch your startup to five AI-powered investors, negotiate in real time, and discover what it takes to earn a yes.</p>
        <div className="hero-actions"><button className="btn btn-primary btn-lg" onClick={() => navigate('/roles')}>Enter the arena <ArrowRight size={17}/></button><a href="#how" className="watch-link"><span><Play size={13} fill="currentColor"/></span> See how it works</a></div>
        <div className="hero-proof"><div className="avatar-stack"><i>AS</i><i>MC</i><i>PM</i><i>DB</i><i>SL</i></div><div><strong>5 unique investor minds</strong><small>One arena. Endless possibilities.</small></div></div>
      </div>
      <div className="hero-visual">
        <div className="orbit orbit-one"/><div className="orbit orbit-two"/>
        <div className="arena-window">
          <div className="arena-window-head"><span><i className="live-dot"/> LIVE PITCH SESSION</span><span className="session-time">08:42</span></div>
          <div className="stage-center"><div className="stage-glow"/><div className="stage-logo"><Sparkles size={30}/></div><div className="stage-title">NORTHSTAR <b>HEALTH</b></div><div className="stage-subtitle">Making preventive care accessible to everyone</div><div className="stage-tag">SEED ROUND · INDIA</div></div>
          <div className="mini-investors">{['AS','MC','PM','DB','SL'].map((x,i)=><div className={`mini-investor mini-${i}`} key={x}><span>{x}</span><small>{['Ava','Marcus','Priya','Daniel','Sofia'][i]}</small></div>)}</div>
        </div>
        <div className="floating-card offer-float"><div className="float-icon"><TrendingUp size={17}/></div><div><small>INVESTMENT OFFER</small><strong>₹1.00 Cr</strong><span className="positive">+ Strong interest</span></div></div>
        <div className="floating-card score-float"><div className="score-ring">92<span>/100</span></div><div><small>PITCH STRENGTH</small><strong>Investor ready</strong><span>Top 8% this week</span></div></div>
      </div>
    </section>
    <section className="trust-strip"><span>BUILT FOR THE NEXT GENERATION OF FOUNDERS</span><div><b>01</b> Pitch smarter</div><div><b>02</b> Negotiate sharper</div><div><b>03</b> Close with confidence</div></section>
    <section className="landing-features" id="features"><div className="section-kicker">THE ARENA ADVANTAGE</div><h2>Everything you need to<br/><span>make your case.</span></h2><div className="feature-grid"><article><div className="feature-icon purple"><Users/></div><h3>Five investor perspectives</h3><p>Meet original AI personas with distinct investment theses, questions and negotiation styles.</p></article><article><div className="feature-icon blue"><Zap/></div><h3>Live negotiation</h3><p>Experience structured offers, counteroffers, deadlines and follow-up questions.</p></article><article><div className="feature-icon green"><ShieldCheck/></div><h3>Numbers that make sense</h3><p>Explore valuation, dilution and royalty scenarios with transparent calculations.</p></article></div></section>
    <section className="how-section" id="how"><div><div className="section-kicker">YOUR JOURNEY</div><h2>From pitch deck<br/>to <span>deal done.</span></h2><p className="muted-copy">A guided simulation designed to make every founder a better negotiator.</p><button className="btn btn-primary" onClick={() => navigate('/roles')}>Start your pitch <ArrowRight size={16}/></button></div><div className="journey-list"><div><b>01</b><span><strong>Upload your story</strong><small>Share your pitch deck and review extracted business metrics.</small></span><CheckCircle2/></div><div><b>02</b><span><strong>Face the investors</strong><small>Answer questions from five distinct investor personas.</small></span><CheckCircle2/></div><div><b>03</b><span><strong>Find your terms</strong><small>Compare offers, make counteroffers and negotiate your deal.</small></span><CheckCircle2/></div><div><b>04</b><span><strong>Learn from the outcome</strong><small>Review your scorecard, feedback and complete deal history.</small></span><CheckCircle2/></div></div></section>
    <footer className="landing-footer"><Logo/><span>© 2026 Pitch Arena. Built for bold ideas.</span><span>Practice the pitch. Own the room.</span></footer>
  </div>
}
