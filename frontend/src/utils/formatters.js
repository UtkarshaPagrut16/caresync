/** Date/number formatting helpers (Indian English formats). */

/** Local date as "YYYY-MM-DD". (toISOString() would give the UTC date, which is wrong after 18:30 IST.) */
export function toISODate(date = new Date()) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function todayISO() {
  return toISODate(new Date());
}

/** Parses "YYYY-MM-DD" as a LOCAL date (new Date("2026-11-22") would be parsed as UTC). */
export function parseISODate(value) {
  if (!value) return null;
  const [y, m, d] = value.split('-').map(Number);
  return new Date(y, m - 1, d);
}

/** "2026-11-22" -> "22 Nov 2026" */
export function formatDate(value) {
  const date = typeof value === 'string' ? parseISODate(value) : value;
  if (!date || Number.isNaN(date.getTime())) return '—';
  return date.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
}

/** "2026-11-22" -> "Sun, 22 Nov" */
export function formatShortDay(value) {
  const date = parseISODate(value);
  if (!date) return '—';
  return date.toLocaleDateString('en-IN', { weekday: 'short', day: '2-digit', month: 'short' });
}

/** "2026-11-22T16:21:05" -> "22 Nov 2026, 4:21 pm" */
export function formatDateTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

/** "14:30" -> "2:30 pm" */
export function formatTime(value) {
  if (!value) return '—';
  const [h, m] = value.split(':').map(Number);
  const suffix = h >= 12 ? 'pm' : 'am';
  const hour12 = h % 12 === 0 ? 12 : h % 12;
  return `${hour12}:${String(m).padStart(2, '0')} ${suffix}`;
}

export function formatTimeRange(start, end) {
  return `${formatTime(start)} – ${formatTime(end)}`;
}

/** 1200 -> "₹1,200" */
export function formatCurrency(value) {
  if (value === null || value === undefined || value === '') return '—';
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 }).format(
    Number(value)
  );
}

/** "MONDAY" -> "Monday", "SCHEDULED" -> "Scheduled" */
export function titleCase(value) {
  if (!value) return '';
  return value.charAt(0) + value.slice(1).toLowerCase();
}

/** Age in completed years from "YYYY-MM-DD" (used for live preview in forms). */
export function calculateAge(dateOfBirth, today = new Date()) {
  const dob = parseISODate(dateOfBirth);
  if (!dob) return null;
  let age = today.getFullYear() - dob.getFullYear();
  const beforeBirthday =
    today.getMonth() < dob.getMonth() || (today.getMonth() === dob.getMonth() && today.getDate() < dob.getDate());
  if (beforeBirthday) age -= 1;
  return age;
}

/** "Ravi Kumar" -> "RK" */
export function initials(name) {
  if (!name) return '?';
  const parts = name
    .replace(/^Dr\.?\s+/i, '')
    .trim()
    .split(/\s+/);
  return parts
    .slice(0, 2)
    .map((p) => p.charAt(0).toUpperCase())
    .join('');
}
