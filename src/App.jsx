import { useEffect, useState } from 'react'
import { Routes, Route, Navigate, useLocation } from 'react-router-dom'
import Layout from './components/Layout'
import Landing from './pages/Landing'
import RoleSelection from './pages/RoleSelection'
import FounderDashboard from './pages/FounderDashboard'
import PitchUpload from './pages/PitchUpload'
import NegotiationArena from './pages/NegotiationArena'
import AudienceDashboard from './pages/AudienceDashboard'
import HostPanel from './pages/HostPanel'
import Scorecard from './pages/Scorecard'
import DealHistory from './pages/DealHistory'
import { seedDeals } from './data'

export default function App() {
  const [role,setRole]=useState(()=>localStorage.getItem('pia-role')||'Founder')
  const [startup,setStartup]=useState(()=>{try{return JSON.parse(localStorage.getItem('pia-startup'))}catch{return null}})
  const [offers,setOffers]=useState(()=>{try{return JSON.parse(localStorage.getItem('pia-offers'))||[]}catch{return []}})
  const [deals,setDeals]=useState(()=>{try{return JSON.parse(localStorage.getItem('pia-deals'))||seedDeals}catch{return seedDeals}})
  const location=useLocation()

  useEffect(()=>{localStorage.setItem('pia-role',role)},[role])
  useEffect(()=>{localStorage.setItem('pia-offers',JSON.stringify(offers))},[offers])
  useEffect(()=>{localStorage.setItem('pia-deals',JSON.stringify(deals))},[deals])
  useEffect(()=>{window.scrollTo(0,0)},[location.pathname])
  const addDeal=deal=>setDeals(prev=>[deal,...prev])

  const workspace = (element) => <Layout role={role} setRole={setRole}>{element}</Layout>
  return <Routes>
    <Route path="/" element={<Landing/>}/>
    <Route path="/roles" element={<RoleSelection setRole={setRole}/>}/>
    <Route path="/founder" element={workspace(<FounderDashboard startup={startup} deals={deals}/>)} />
    <Route path="/upload" element={workspace(<PitchUpload startup={startup} setStartup={setStartup}/>)} />
    <Route path="/arena" element={workspace(<NegotiationArena startup={startup} offers={offers} setOffers={setOffers} addDeal={addDeal}/>)} />
    <Route path="/audience" element={workspace(<AudienceDashboard/>)} />
    <Route path="/host" element={workspace(<HostPanel/>)} />
    <Route path="/scorecard" element={workspace(<Scorecard startup={startup} offers={offers}/>)} />
    <Route path="/history" element={workspace(<DealHistory deals={deals}/>)} />
    <Route path="*" element={<Navigate to="/" replace/>}/>
  </Routes>
}
