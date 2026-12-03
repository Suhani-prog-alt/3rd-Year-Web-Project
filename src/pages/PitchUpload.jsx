import { useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { UploadCloud, FileText, X, CheckCircle2, Sparkles, ArrowRight, ArrowLeft, LoaderCircle, AlertCircle, RefreshCw } from 'lucide-react'
import * as pdfjsLib from 'pdfjs-dist'
import { investors } from '../data'

pdfjsLib.GlobalWorkerOptions.workerSrc = new URL('pdfjs-dist/build/pdf.worker.min.mjs', import.meta.url).toString()

const initial = { startupName: 'Northstar Health', tagline: 'Making preventive healthcare accessible to everyone', industry: 'HealthTech', stage: 'Seed', revenue: '₹24,00,000', users: '12,500', ask: '10000000', valuation: '100000000', problem: 'Preventive healthcare is expensive, fragmented and difficult to access for millions of people.', solution: 'An AI-powered preventive care platform connecting people with affordable screenings and personalised health insights.' }

export default function PitchUpload({ startup, setStartup }) {
  const inputRef = useRef(null)
  const navigate = useNavigate()
  const [file, setFile] = useState(null)
  const [extracting, setExtracting] = useState(false)
  const [error, setError] = useState('')
  const [form, setForm] = useState(startup || initial)
  const [extracted, setExtracted] = useState(false)

  const update = (key, value) => setForm(prev => ({...prev, [key]: value}))
  async function handleFile(selected) {
    if (!selected) return
    if (selected.type !== 'application/pdf' && !selected.name.toLowerCase().endsWith('.pdf')) { setError('Please upload a PDF file.'); return }
    if (selected.size > 15 * 1024 * 1024) { setError('File is larger than 15 MB. Please choose a smaller PDF.'); return }
    setError(''); setFile(selected); setExtracting(true); setExtracted(false)
    try {
      const bytes = await selected.arrayBuffer()
      const pdf = await pdfjsLib.getDocument({ data: bytes }).promise
      let text = ''
      for (let pageNum = 1; pageNum <= Math.min(pdf.numPages, 8); pageNum++) {
        const page = await pdf.getPage(pageNum)
        const content = await page.getTextContent()
        text += content.items.map(item => item.str).join(' ') + ' '
      }
      // Best-effort field suggestions from extracted text; founder reviews and edits every field.
      const lines = text.split(/\\n|(?<=[.!?])\\s+/).map(x => x.trim()).filter(Boolean)
      const likelyName = lines.find(x => x.length > 3 && x.length < 55 && !/confidential|pitch deck|business plan/i.test(x))
      if (likelyName && !startup) update('startupName', likelyName.slice(0, 48))
      setExtracted(true)
      if (!text.trim()) setError('The PDF has no selectable text. You can still enter the details manually.')
    } catch (e) {
      setError('We could not read this PDF. You can still complete the details manually.')
      setExtracted(true)
    } finally { setExtracting(false) }
  }

  function submit() {
    const saved = {...form, fileName: file?.name || startup?.fileName || 'Demo pitch deck.pdf', updatedAt: new Date().toISOString()}
    setStartup(saved)
    localStorage.setItem('pia-startup', JSON.stringify(saved))
    navigate('/arena')
  }

  return <div className="page-stack narrow-page">
    <div className="breadcrumb"><button onClick={() => navigate('/founder')}><ArrowLeft size={14}/> Dashboard</button><span>/</span><strong>Pitch workspace</strong></div>
    <div className="page-intro"><div className="section-kicker">FOUNDER WORKSPACE · STEP 01</div><h2>Let your story <span>do the talking.</span></h2><p>Upload your pitch deck. We'll help structure the important details before you meet the investors.</p></div>
    <div className="upload-layout">
      <section className="panel upload-panel"><div className="panel-heading"><div><h3>Upload your pitch deck</h3><p>PDF format · Maximum file size 15 MB</p></div><span className="step-count">01 / 02</span></div>
        <div className={`dropzone ${file ? 'has-file' : ''}`} onDragOver={e=>e.preventDefault()} onDrop={e=>{e.preventDefault();handleFile(e.dataTransfer.files[0])}} onClick={()=>inputRef.current?.click()}>
          <input ref={inputRef} type="file" accept=".pdf,application/pdf" hidden onChange={e=>handleFile(e.target.files[0])}/>
          {extracting ? <><LoaderCircle size={34} className="spin-icon"/><strong>Reading your pitch deck...</strong><span>Extracting text and identifying key details</span></> : file ? <><div className="file-icon"><FileText size={24}/></div><strong>{file.name}</strong><span>{(file.size/1024/1024).toFixed(2)} MB · PDF document</span><span className="replace-link">Click to replace file</span></> : <><div className="upload-icon"><UploadCloud size={26}/></div><strong>Drop your pitch deck here</strong><span>or <b>browse files</b> from your computer</span><small>PDF only · Up to 15 MB</small></>}
        </div>
        {error && <div className="inline-alert"><AlertCircle size={15}/>{error}</div>}
        {extracted && !extracting && <div className="extract-success"><CheckCircle2 size={17}/><div><strong>Document processed</strong><span>Review the suggested details below and make any corrections.</span></div><button onClick={()=>{setFile(null);setExtracted(false)}}><RefreshCw size={14}/></button></div>}
        <div className="privacy-note"><ShieldIcon/> Your pitch deck stays in this browser demo. Backend storage can be connected later.</div>
      </section>
      <aside className="panel extraction-aside"><div className="ai-badge"><Sparkles size={14}/> AI EXTRACTION</div><h3>From slides to<br/><span>startup story.</span></h3><p>We'll identify the essentials investors care about.</p><div className="extraction-steps"><div><i className={extracted?'complete':''}>1</i><span><strong>Read your deck</strong><small>Extract text from PDF pages</small></span></div><div><i className={extracted?'complete':''}>2</i><span><strong>Structure the details</strong><small>Organise your business metrics</small></span></div><div><i>3</i><span><strong>Founder review</strong><small>You stay in control of every field</small></span></div></div></aside>
    </div>
    <section className="panel form-panel"><div className="panel-heading"><div><h3>Review your startup details</h3><p>These details will be shared with the investor personas.</p></div><span className="editable-label">EDITABLE</span></div>
      <div className="form-grid">
        <label className="field full"><span>Startup name</span><input value={form.startupName} onChange={e=>update('startupName',e.target.value)} placeholder="e.g. Northstar Health"/></label>
        <label className="field full"><span>One-line description</span><input value={form.tagline} onChange={e=>update('tagline',e.target.value)} placeholder="What does your startup do?"/></label>
        <label className="field"><span>Industry</span><select value={form.industry} onChange={e=>update('industry',e.target.value)}>{['HealthTech','FinTech','EdTech','SaaS','E-commerce','ClimateTech','AI / DeepTech','Other'].map(x=><option key={x}>{x}</option>)}</select></label>
        <label className="field"><span>Funding stage</span><select value={form.stage} onChange={e=>update('stage',e.target.value)}>{['Pre-seed','Seed','Series A','Series B','Growth'].map(x=><option key={x}>{x}</option>)}</select></label>
        <label className="field"><span>Monthly revenue (₹)</span><input value={form.revenue} onChange={e=>update('revenue',e.target.value)}/></label>
        <label className="field"><span>Active users / customers</span><input value={form.users} onChange={e=>update('users',e.target.value)}/></label>
        <label className="field"><span>Investment ask (₹)</span><input type="number" value={form.ask} onChange={e=>update('ask',e.target.value)}/></label>
        <label className="field"><span>Pre-money valuation (₹)</span><input type="number" value={form.valuation} onChange={e=>update('valuation',e.target.value)}/></label>
        <label className="field full"><span>Problem statement</span><textarea rows="3" value={form.problem} onChange={e=>update('problem',e.target.value)}/></label>
        <label className="field full"><span>Your solution</span><textarea rows="3" value={form.solution} onChange={e=>update('solution',e.target.value)}/></label>
      </div>
      <div className="form-footer"><span><ShieldIcon/> You can edit these details at any time.</span><button className="btn btn-primary" onClick={submit} disabled={!form.startupName.trim()}>Save & enter arena <ArrowRight size={16}/></button></div>
    </section>
  </div>
}
function ShieldIcon(){return <span className="tiny-shield">✓</span>}
