export default function MetricCard({ label, value, change, icon: Icon, tone = 'violet', note }) {
  return <div className="metric-card"><div className="metric-top"><span>{label}</span><div className={`metric-icon ${tone}`}>{Icon && <Icon size={17}/>}</div></div><div className="metric-value">{value}</div><div className="metric-bottom">{change && <span className="positive">{change}</span>}<span>{note}</span></div></div>
}
