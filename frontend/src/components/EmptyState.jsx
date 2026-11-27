import Icon from './Icon.jsx';

/** Friendly message shown when a list has no rows, with an optional action button. */
export default function EmptyState({ icon = 'search', title, message, action }) {
  return (
    <div className="empty-state">
      <div className="empty-icon">
        <Icon name={icon} size={26} />
      </div>
      <h3>{title}</h3>
      {message && <p className="text-muted">{message}</p>}
      {action}
    </div>
  );
}
