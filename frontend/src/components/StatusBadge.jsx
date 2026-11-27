import { titleCase } from '../utils/formatters.js';

const TONES = {
  UP: 'success',
  DOWN: 'danger',
  SCHEDULED: 'info',
  CONFIRMED: 'primary',
  COMPLETED: 'success',
  CANCELLED: 'danger',
  ACTIVE: 'success',
  INACTIVE: 'muted',
  PENDING: 'warning',
};

/** Coloured pill for appointment, doctor, user and system statuses. */
export default function StatusBadge({ status, label }) {
  const tone = TONES[status] || 'muted';
  return <span className={`badge badge-${tone}`}>{label || titleCase(status) || 'Unknown'}</span>;
}
