import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import Icon from '../components/Icon.jsx';
import { doctorService } from '../services/doctorService.js';
import { availabilityService } from '../services/availabilityService.js';
import { appointmentService } from '../services/appointmentService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage } from '../utils/errorUtils.js';
import { formatCurrency, formatDate, formatTime, initials, titleCase, todayISO } from '../utils/formatters.js';
import { DAYS_OF_WEEK } from '../utils/constants.js';

export default function DoctorDetailsPage() {
  const { id } = useParams();
  const { user, hasRole } = useAuth();
  const toast = useToast();
  const [doctor, setDoctor] = useState(null);
  const [schedule, setSchedule] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [confirmToggle, setConfirmToggle] = useState(false);
  const [busy, setBusy] = useState(false);

  const isAdmin = hasRole('ADMIN');
  // Doctors may only list their own appointments, so another doctor's page hides that section.
  const canSeeAppointments = !hasRole('DOCTOR') || user.doctorId === Number(id);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [d, s, a] = await Promise.all([
        doctorService.get(id),
        availabilityService.listByDoctor(id),
        canSeeAppointments ? appointmentService.list({ doctorId: id, from: todayISO() }) : Promise.resolve([]),
      ]);
      setDoctor(d);
      setSchedule(s);
      setAppointments(
        a
          .filter((x) => x.status === 'SCHEDULED' || x.status === 'CONFIRMED')
          .sort((x, y) => `${x.appointmentDate} ${x.startTime}`.localeCompare(`${y.appointmentDate} ${y.startTime}`))
      );
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [id, canSeeAppointments]);

  useEffect(() => {
    load();
  }, [load]);

  const toggleActive = async () => {
    setBusy(true);
    try {
      const updated = await doctorService.setActive(id, !doctor.active);
      setDoctor(updated);
      toast.success(`${updated.fullName} is now ${updated.active ? 'active' : 'inactive'}.`);
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
      setConfirmToggle(false);
    }
  };

  if (loading && !doctor) return <Spinner label="Loading doctor..." />;
  if (error) return <ErrorState message={error} onRetry={load} />;
  if (!doctor) return null;

  const byDay = Object.fromEntries(schedule.map((s) => [s.dayOfWeek, s]));

  return (
    <>
      <PageHeader
        title={doctor.fullName}
        subtitle={`${doctor.specialization} · ${doctor.qualification}`}
        actions={
          <>
            <Link to="/doctors" className="btn btn-outline"><Icon name="back" size={16} /> Doctors</Link>
            {(isAdmin || user.doctorId === doctor.id) && (
              <Link to={`/availability?doctorId=${doctor.id}`} className="btn btn-outline"><Icon name="clock" size={16} /> Manage schedule</Link>
            )}
            {isAdmin && (
              <>
                <Link to={`/doctors/${doctor.id}/edit`} className="btn btn-outline"><Icon name="edit" size={16} /> Edit</Link>
                <button type="button" className="btn btn-outline" onClick={() => setConfirmToggle(true)}>
                  <Icon name="power" size={16} /> {doctor.active ? 'Deactivate' : 'Activate'}
                </button>
              </>
            )}
            {hasRole('ADMIN', 'RECEPTIONIST') && doctor.active && (
              <Link to={`/appointments/book?doctorId=${doctor.id}`} className="btn btn-primary"><Icon name="calendar" size={16} /> Book</Link>
            )}
          </>
        }
      />

      <div className="details-grid">
        <section className="card profile-card">
          <div className="profile-head">
            <span className="avatar avatar-lg">{initials(doctor.fullName)}</span>
            <div>
              <h2>{doctor.fullName}</h2>
              <StatusBadge status={doctor.active ? 'ACTIVE' : 'INACTIVE'} />
            </div>
          </div>
          <dl className="info-list">
            <div><dt>Specialization</dt><dd>{doctor.specialization}</dd></div>
            <div><dt>Qualification</dt><dd>{doctor.qualification}</dd></div>
            <div><dt>Experience</dt><dd>{doctor.experienceYears} years</dd></div>
            <div><dt>Consultation fee</dt><dd>{formatCurrency(doctor.consultationFee)}</dd></div>
            <div><dt>Phone</dt><dd>{doctor.phone}</dd></div>
            <div><dt>Email</dt><dd>{doctor.email}</dd></div>
            <div><dt>Login account</dt><dd>{doctor.hasUserAccount ? 'Linked' : 'Not linked'}</dd></div>
          </dl>
        </section>

        <section className="card">
          <div className="card-header"><h2>Weekly schedule</h2></div>
          <table className="table schedule-table">
            <tbody>
              {DAYS_OF_WEEK.map((day) => {
                const s = byDay[day];
                return (
                  <tr key={day}>
                    <th scope="row">{titleCase(day)}</th>
                    <td>
                      {s && s.active ? (
                        <>
                          {formatTime(s.startTime)} – {formatTime(s.endTime)}
                          <small className="cell-sub">{s.slotDurationMinutes}-minute slots · {s.slotsPerDay} per day</small>
                        </>
                      ) : (
                        <span className="text-muted">{s ? 'Paused' : 'Not working'}</span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </section>
      </div>

      {canSeeAppointments && (
        <section className="card">
          <div className="card-header"><h2>Upcoming appointments ({appointments.length})</h2></div>
          {appointments.length === 0 ? (
            <EmptyState icon="calendar" title="No upcoming appointments" />
          ) : (
            <div className="table-wrap">
              <table className="table">
                <thead><tr><th>Date</th><th>Time</th><th>Patient</th><th>Reason</th><th>Status</th></tr></thead>
                <tbody>
                  {appointments.map((a) => (
                    <tr key={a.id}>
                      <td>{formatDate(a.appointmentDate)}</td>
                      <td>{formatTime(a.startTime)}</td>
                      <td><Link to={`/patients/${a.patientId}`} className="link">{a.patientName}</Link></td>
                      <td>{a.reason || '—'}</td>
                      <td><StatusBadge status={a.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}

      {confirmToggle && (
        <ConfirmDialog
          title={doctor.active ? 'Deactivate doctor' : 'Activate doctor'}
          message={doctor.active
            ? `Deactivate ${doctor.fullName}? Existing appointments stay, but no new bookings will be accepted.`
            : `Activate ${doctor.fullName} so new appointments can be booked?`}
          confirmLabel={doctor.active ? 'Deactivate' : 'Activate'}
          tone="primary"
          busy={busy}
          onConfirm={toggleActive}
          onCancel={() => setConfirmToggle(false)}
        />
      )}
    </>
  );
}
