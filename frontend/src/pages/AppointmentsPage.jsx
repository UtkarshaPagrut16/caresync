import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import SearchInput from '../components/SearchInput.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import MedicalRecordModal from '../components/MedicalRecordModal.jsx';
import Icon from '../components/Icon.jsx';
import { appointmentService } from '../services/appointmentService.js';
import { doctorService } from '../services/doctorService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useToast } from '../hooks/useToast.js';
import { useDebounce } from '../hooks/useDebounce.js';
import { getErrorMessage } from '../utils/errorUtils.js';
import { APPOINTMENT_STATUSES } from '../utils/constants.js';
import { formatDate, formatTimeRange, titleCase, todayISO } from '../utils/formatters.js';

const VIEWS = [
  { key: 'all', label: 'All' },
  { key: 'today', label: 'Today' },
  { key: 'upcoming', label: 'Upcoming' },
  { key: 'past', label: 'Past' },
];

/** Confirmation texts for status changes. */
const STATUS_ACTIONS = {
  CONFIRMED: { label: 'Confirm', title: 'Confirm appointment', tone: 'primary' },
  COMPLETED: { label: 'Mark completed', title: 'Complete appointment', tone: 'primary' },
  CANCELLED: { label: 'Cancel appointment', title: 'Cancel appointment', tone: 'danger' },
};

export default function AppointmentsPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const isDoctor = hasRole('DOCTOR');
  const isFrontDesk = hasRole('ADMIN', 'RECEPTIONIST');
  const canWriteRecords = hasRole('ADMIN', 'DOCTOR');

  const [view, setView] = useState('all');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search);
  const [date, setDate] = useState('');
  const [status, setStatus] = useState('');
  const [doctorId, setDoctorId] = useState('');
  const [doctors, setDoctors] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [pending, setPending] = useState(null); // { appointment, action: 'CONFIRMED' | 'COMPLETED' | 'CANCELLED' | 'DELETE' }
  const [busy, setBusy] = useState(false);
  const [recordFor, setRecordFor] = useState(null);

  useEffect(() => {
    if (isDoctor) return;
    doctorService.list().then(setDoctors).catch(() => setDoctors([]));
  }, [isDoctor]);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    const today = todayISO();
    const filters = { search: debouncedSearch, status, doctorId, date };
    if (!date) {
      if (view === 'today') filters.date = today;
      if (view === 'upcoming') filters.from = today;
      if (view === 'past') filters.to = today;
    }
    try {
      let list = await appointmentService.list(filters);
      if (view === 'upcoming') {
        list = [...list].sort((a, b) => `${a.appointmentDate} ${a.startTime}`.localeCompare(`${b.appointmentDate} ${b.startTime}`));
      }
      setAppointments(list);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch, status, doctorId, date, view]);

  useEffect(() => {
    load();
  }, [load]);

  const runPending = async () => {
    const { appointment, action } = pending;
    setBusy(true);
    try {
      if (action === 'DELETE') {
        await appointmentService.remove(appointment.id);
        toast.success('Appointment deleted.');
      } else {
        await appointmentService.updateStatus(appointment.id, action);
        toast.success(`Appointment ${titleCase(action).toLowerCase()}.`);
      }
      load();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
      setPending(null);
    }
  };

  const today = todayISO();
  const isActive = (a) => a.status === 'SCHEDULED' || a.status === 'CONFIRMED';
  const clearFilters = () => {
    setSearch('');
    setDate('');
    setStatus('');
    setDoctorId('');
    setView('all');
  };
  const filtersActive = search || date || status || doctorId || view !== 'all';

  return (
    <>
      <PageHeader
        title="Appointments"
        subtitle={isDoctor ? 'Your appointments' : 'Book, reschedule, confirm and cancel appointments'}
        actions={isFrontDesk && <Link to="/appointments/book" className="btn btn-primary"><Icon name="plus" size={16} /> Book appointment</Link>}
      />

      <div className="card">
        <div className="tabs" role="tablist">
          {VIEWS.map((v) => (
            <button key={v.key} type="button" role="tab" aria-selected={view === v.key} className={`tab ${view === v.key ? 'active' : ''}`} onClick={() => { setView(v.key); setDate(''); }}>
              {v.label}
            </button>
          ))}
        </div>
        <div className="toolbar">
          <SearchInput value={search} onChange={setSearch} placeholder="Search patient, phone or doctor" label="Search appointments" />
          <input type="date" aria-label="Filter by date" value={date} onChange={(e) => { setDate(e.target.value); setView('all'); }} />
          <select aria-label="Filter by status" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All statuses</option>
            {APPOINTMENT_STATUSES.map((s) => (
              <option key={s} value={s}>{titleCase(s)}</option>
            ))}
          </select>
          {!isDoctor && (
            <select aria-label="Filter by doctor" value={doctorId} onChange={(e) => setDoctorId(e.target.value)}>
              <option value="">All doctors</option>
              {doctors.map((d) => (
                <option key={d.id} value={d.id}>{d.fullName}</option>
              ))}
            </select>
          )}
          {filtersActive && <button type="button" className="btn btn-outline btn-sm" onClick={clearFilters}>Clear filters</button>}
        </div>

        {error && <ErrorState message={error} onRetry={load} />}
        {loading && <Spinner label="Loading appointments..." />}
        {!loading && !error && appointments.length === 0 && (
          <EmptyState
            icon="calendar"
            title="No appointments found"
            message={filtersActive ? 'Try changing or clearing the filters.' : 'Booked appointments will appear here.'}
            action={isFrontDesk && <Link to="/appointments/book" className="btn btn-primary">Book an appointment</Link>}
          />
        )}

        {!loading && appointments.length > 0 && (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Time</th>
                  <th>Patient</th>
                  {!isDoctor && <th>Doctor</th>}
                  <th>Reason</th>
                  <th>Status</th>
                  <th className="actions-col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {appointments.map((a) => {
                  const notFuture = a.appointmentDate <= today;
                  return (
                    <tr key={a.id}>
                      <td>{formatDate(a.appointmentDate)}{a.appointmentDate === today && <small className="cell-sub today-tag">Today</small>}</td>
                      <td className="nowrap">{formatTimeRange(a.startTime, a.endTime)}</td>
                      <td>
                        <Link to={`/patients/${a.patientId}`} className="link">{a.patientName}</Link>
                        <small className="cell-sub">{a.patientPhone}</small>
                      </td>
                      {!isDoctor && <td>{a.doctorName}<small className="cell-sub">{a.specialization}</small></td>}
                      <td>{a.reason || '—'}</td>
                      <td>
                        <StatusBadge status={a.status} />
                        {a.hasMedicalRecord && <small className="cell-sub">Record added</small>}
                      </td>
                      <td className="actions-col">
                        <div className="row-actions wrap">
                          {a.status === 'SCHEDULED' && (
                            <button type="button" className="btn btn-outline btn-xs" onClick={() => setPending({ appointment: a, action: 'CONFIRMED' })}>Confirm</button>
                          )}
                          {isActive(a) && notFuture && (
                            <button type="button" className="btn btn-outline btn-xs" onClick={() => setPending({ appointment: a, action: 'COMPLETED' })}>Complete</button>
                          )}
                          {canWriteRecords && !a.hasMedicalRecord && a.status !== 'CANCELLED' && notFuture && (
                            <button type="button" className="btn btn-primary btn-xs" onClick={() => setRecordFor(a)}>Add record</button>
                          )}
                          {isFrontDesk && isActive(a) && (
                            <>
                              <button type="button" className="btn btn-outline btn-xs" onClick={() => navigate(`/appointments/${a.id}/reschedule`)}>Reschedule</button>
                              <button type="button" className="btn btn-danger-outline btn-xs" onClick={() => setPending({ appointment: a, action: 'CANCELLED' })}>Cancel</button>
                            </>
                          )}
                          {hasRole('ADMIN') && !a.hasMedicalRecord && (
                            <button type="button" className="icon-btn icon-danger" title="Delete appointment" aria-label="Delete appointment" onClick={() => setPending({ appointment: a, action: 'DELETE' })}>
                              <Icon name="trash" size={16} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {pending && (
        <ConfirmDialog
          title={pending.action === 'DELETE' ? 'Delete appointment' : STATUS_ACTIONS[pending.action].title}
          message={`${pending.appointment.patientName} with ${pending.appointment.doctorName} on ${formatDate(pending.appointment.appointmentDate)}, ${formatTimeRange(pending.appointment.startTime, pending.appointment.endTime)}.${
            pending.action === 'CANCELLED' ? ' The time slot will become free for other patients.' : ''
          }${pending.action === 'DELETE' ? ' This permanently removes the appointment.' : ''}`}
          confirmLabel={pending.action === 'DELETE' ? 'Delete' : STATUS_ACTIONS[pending.action].label}
          tone={pending.action === 'DELETE' ? 'danger' : STATUS_ACTIONS[pending.action].tone}
          busy={busy}
          onConfirm={runPending}
          onCancel={() => setPending(null)}
        />
      )}
      {recordFor && (
        <MedicalRecordModal
          mode="create"
          appointment={recordFor}
          onClose={() => setRecordFor(null)}
          onSaved={() => {
            setRecordFor(null);
            load();
          }}
        />
      )}
    </>
  );
}
