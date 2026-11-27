import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import SearchInput from '../components/SearchInput.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import Icon from '../components/Icon.jsx';
import { doctorService } from '../services/doctorService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useToast } from '../hooks/useToast.js';
import { useDebounce } from '../hooks/useDebounce.js';
import { getErrorMessage } from '../utils/errorUtils.js';
import { formatCurrency, initials } from '../utils/formatters.js';

const DAY_SHORT = { MONDAY: 'Mon', TUESDAY: 'Tue', WEDNESDAY: 'Wed', THURSDAY: 'Thu', FRIDAY: 'Fri', SATURDAY: 'Sat', SUNDAY: 'Sun' };

export default function DoctorsPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const isAdmin = hasRole('ADMIN');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search);
  const [specialization, setSpecialization] = useState('');
  const [status, setStatus] = useState('');
  const [specializations, setSpecializations] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [pending, setPending] = useState(null); // { type: 'delete' | 'toggle', doctor }
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const active = status === '' ? undefined : status === 'ACTIVE';
      const [list, specs] = await Promise.all([
        doctorService.list({ search: debouncedSearch, specialization, active }),
        doctorService.specializations(),
      ]);
      setDoctors(list);
      setSpecializations(specs);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch, specialization, status]);

  useEffect(() => {
    load();
  }, [load]);

  const runPending = async () => {
    const { type, doctor } = pending;
    setBusy(true);
    try {
      if (type === 'delete') {
        await doctorService.remove(doctor.id);
        toast.success(`${doctor.fullName} was deleted.`);
      } else {
        await doctorService.setActive(doctor.id, !doctor.active);
        toast.success(`${doctor.fullName} is now ${doctor.active ? 'inactive' : 'active'}.`);
      }
      load();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
      setPending(null);
    }
  };

  const filtersActive = search || specialization || status;

  return (
    <>
      <PageHeader
        title="Doctors"
        subtitle="Clinic doctors, specializations and availability"
        actions={isAdmin && <Link to="/doctors/new" className="btn btn-primary"><Icon name="plus" size={16} /> Add doctor</Link>}
      />

      <div className="card">
        <div className="toolbar">
          <SearchInput value={search} onChange={setSearch} placeholder="Search by doctor name" label="Search doctors" />
          <select aria-label="Filter by specialization" value={specialization} onChange={(e) => setSpecialization(e.target.value)}>
            <option value="">All specializations</option>
            {specializations.map((s) => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
          <select aria-label="Filter by status" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
          {filtersActive && (
            <button type="button" className="btn btn-outline btn-sm" onClick={() => { setSearch(''); setSpecialization(''); setStatus(''); }}>
              Clear filters
            </button>
          )}
        </div>

        {error && <ErrorState message={error} onRetry={load} />}
        {loading && <Spinner label="Loading doctors..." />}
        {!loading && !error && doctors.length === 0 && (
          <EmptyState
            icon="doctor"
            title={filtersActive ? 'No doctors match these filters' : 'No doctors yet'}
            action={isAdmin && !filtersActive && <Link to="/doctors/new" className="btn btn-primary">Add first doctor</Link>}
          />
        )}

        {!loading && doctors.length > 0 && (
          <div className="doctor-grid">
            {doctors.map((d) => (
              <article key={d.id} className={`doctor-card ${d.active ? '' : 'is-inactive'}`}>
                <div className="doctor-card-head">
                  <span className="avatar">{initials(d.fullName)}</span>
                  <div>
                    <Link to={`/doctors/${d.id}`} className="link"><h3>{d.fullName}</h3></Link>
                    <p className="text-muted">{d.specialization}</p>
                  </div>
                  <StatusBadge status={d.active ? 'ACTIVE' : 'INACTIVE'} />
                </div>
                <dl className="mini-list">
                  <div><dt>Qualification</dt><dd>{d.qualification}</dd></div>
                  <div><dt>Experience</dt><dd>{d.experienceYears} years</dd></div>
                  <div><dt>Fee</dt><dd>{formatCurrency(d.consultationFee)}</dd></div>
                </dl>
                <div className="day-chips" aria-label="Working days">
                  {Object.entries(DAY_SHORT).map(([day, short]) => (
                    <span key={day} className={`day-chip ${d.workingDays.includes(day) ? 'on' : ''}`}>{short}</span>
                  ))}
                </div>
                <div className="doctor-card-actions">
                  <Link to={`/doctors/${d.id}`} className="btn btn-outline btn-sm">View profile</Link>
                  {isAdmin && (
                    <>
                      <Link to={`/doctors/${d.id}/edit`} className="icon-btn" title="Edit" aria-label={`Edit ${d.fullName}`}><Icon name="edit" size={16} /></Link>
                      <button type="button" className="icon-btn" title={d.active ? 'Deactivate' : 'Activate'} aria-label={d.active ? `Deactivate ${d.fullName}` : `Activate ${d.fullName}`} onClick={() => setPending({ type: 'toggle', doctor: d })}>
                        <Icon name="power" size={16} />
                      </button>
                      <button type="button" className="icon-btn icon-danger" title="Delete" aria-label={`Delete ${d.fullName}`} onClick={() => setPending({ type: 'delete', doctor: d })}>
                        <Icon name="trash" size={16} />
                      </button>
                    </>
                  )}
                </div>
              </article>
            ))}
          </div>
        )}
      </div>

      {pending && (
        <ConfirmDialog
          title={pending.type === 'delete' ? 'Delete doctor' : pending.doctor.active ? 'Deactivate doctor' : 'Activate doctor'}
          message={
            pending.type === 'delete'
              ? `Delete ${pending.doctor.fullName}? Doctors with appointment history cannot be deleted — deactivate them instead.`
              : pending.doctor.active
                ? `Deactivate ${pending.doctor.fullName}? Existing appointments stay, but no new bookings will be accepted.`
                : `Activate ${pending.doctor.fullName} so new appointments can be booked?`
          }
          confirmLabel={pending.type === 'delete' ? 'Delete' : pending.doctor.active ? 'Deactivate' : 'Activate'}
          tone={pending.type === 'delete' ? 'danger' : 'primary'}
          busy={busy}
          onConfirm={runPending}
          onCancel={() => setPending(null)}
        />
      )}
    </>
  );
}
