import Icon from './Icon.jsx';

export default function StatCard({ label, value, icon, tone = 'primary', hint }) {
  return (
    <div className="card stat-card">
      <div className={`stat-icon stat-${tone}`}>
        <Icon name={icon} size={22} />
      </div>
      <div>
        <p className="stat-label">{label}</p>
        <p className="stat-value">{value}</p>
        {hint && <p className="stat-hint">{hint}</p>}
      </div>
    </div>
  );
}
