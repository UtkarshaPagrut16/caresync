import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import StatCard from '../components/StatCard.jsx';
import BarChart from '../components/BarChart.jsx';
import DonutChart from '../components/DonutChart.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import Icon from '../components/Icon.jsx';
import { dashboardService } from '../services/dashboardService.js';
import { useAuth } from '../hooks/useAuth.js';
import { getErrorMessage } from '../utils/errorUtils.js';
import { formatDate, formatShortDay, formatTime } from '../utils/formatters.js';

const STATUS_COLORS = {
  SCHEDULED: '#0b7285',
  CONFIRMED: '#1e6fd9',
  COMPLETED: '#12805c',
  CANCELLED: '#c62f3d',
};

/** All numbers are loaded from GET /api/dashboard/stats (counted in MySQL at request time). */
export default function DashboardPage() {
  const { user, hasRole } = useAuth();
  const [stats, setStats] = useState(null);
  const [recent, setRecent] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [s, r] = await Promise.all([dashboardService.stats(), dashboardService.recentAppointments()]);
      setStats(s);
      setRecent(r);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const isDoctor = hasRole('DOCTOR');

  return (
    <>
      <PageHeader
        title={`Hello, ${user.fullName}`}
        subtitle={isDoctor ? 'Your appointments and patients at a glance' : 'Clinic overview for today'}
        actions={
          <>
            <button type="button" className="btn btn-outline" onClick={load} disabled={loading}>
              <Icon name="refresh" size={16} /> Refresh
            </button>
            {hasRole('ADMIN', 'RECEPTIONIST') && (
              <>
                <Link to="/patients/new" className="btn btn-outline">
                  <Icon name="plus" size={16} /> Register patient
                </Link>
                <Link to="/appointments/book" className="btn btn-primary">
                  <Icon name="calendar" size={16} /> Book appointment
                </Link>
              </>
            )}
          </>
        }
      />

      {loading && !stats && <Spinner label="Loading dashboard..." />}
      {error && <ErrorState message={error} onRetry={load} />}

      {stats && (
        <>
          <div className="stat-grid">
            <StatCard label={isDoctor ? 'My patients' : 'Registered patients'} value={stats.totalPatients} icon="patients" />
            <StatCard label="Doctors" value={stats.totalDoctors} icon="doctor" tone="info" hint={`${stats.activeDoctors} active`} />
            <StatCard label="Today's appointments" value={stats.todayAppointments} icon="calendar" tone="primary" />
            <StatCard label="Upcoming" value={stats.upcomingAppointments} icon="clock" tone="warning" hint="after today" />
            <StatCard label="Completed" value={stats.completedAppointments} icon="check" tone="success" />
            <StatCard label="Cancelled" value={stats.cancelledAppointments} icon="x" tone="danger" />
          </div>

          <div className="dashboard-grid">
            <section className="card">
              <div className="card-header">
                <h2>Appointments – next 7 days</h2>
              </div>
              <BarChart
                ariaLabel="Appointments per day for the next 7 days"
                data={stats.nextSevenDays.map((d) => ({ label: formatShortDay(d.date).split(',')[0] + ' ' + d.date.slice(8), value: d.count }))}
              />
            </section>
            <section className="card">
              <div className="card-header">
                <h2>Status breakdown</h2>
              </div>
              <DonutChart
                centerLabel="total"
                segments={Object.entries(stats.statusBreakdown).map(([status, value]) => ({
                  label: status.charAt(0) + status.slice(1).toLowerCase(),
                  value,
                  color: STATUS_COLORS[status],
                }))}
              />
            </section>
          </div>

          <div className="dashboard-grid">
            <section className="card">
              <div className="card-header">
                <h2>Recent appointments</h2>
                <Link to="/appointments" className="link">View all</Link>
              </div>
              {recent.length === 0 ? (
                <EmptyState icon="calendar" title="No appointments yet" message="Booked appointments will appear here." />
              ) : (
                <div className="table-wrap">
                  <table className="table">
                    <thead>
                      <tr>
                        <th>Date</th>
                        <th>Time</th>
                        <th>Patient</th>
                        {!isDoctor && <th>Doctor</th>}
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {recent.map((a) => (
                        <tr key={a.id}>
                          <td>{formatDate(a.appointmentDate)}</td>
                          <td>{formatTime(a.startTime)}</td>
                          <td>
                            <Link to={`/patients/${a.patientId}`} className="link">{a.patientName}</Link>
                          </td>
                          {!isDoctor && <td>{a.doctorName}</td>}
                          <td><StatusBadge status={a.status} /></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>

            <section className="card">
              <div className="card-header">
                <h2>{isDoctor ? 'My schedule today' : 'Doctor availability today'}</h2>
                <Link to="/availability" className="link">Schedules</Link>
              </div>
              {stats.doctorAvailability.length === 0 ? (
                <EmptyState icon="doctor" title="No doctors yet" />
              ) : (
                <ul className="availability-list">
                  {stats.doctorAvailability.map((d) => (
                    <li key={d.doctorId}>
                      <div>
                        <Link to={`/doctors/${d.doctorId}`} className="link"><strong>{d.doctorName}</strong></Link>
                        <small className="text-muted">{d.specialization}</small>
                      </div>
                      <div className="availability-right">
                        {!d.active ? (
                          <StatusBadge status="INACTIVE" />
                        ) : d.workingToday ? (
                          <>
                            <span className="text-muted">{d.todayHours}</span>
                            <span className="slot-usage">{d.bookedToday}/{d.totalSlotsToday} booked</span>
                          </>
                        ) : (
                          <span className="badge badge-muted">Off today</span>
                        )}
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>
        </>
      )}
    </>
  );
}
