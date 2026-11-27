import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import MedicalRecordModal from '../components/MedicalRecordModal.jsx';
import Icon from '../components/Icon.jsx';
import { patientService } from '../services/patientService.js';
import { appointmentService } from '../services/appointmentService.js';
import { medicalRecordService } from '../services/medicalRecordService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage } from '../utils/errorUtils.js';
import { formatDate, formatTime, initials, titleCase } from '../utils/formatters.js';

export default function PatientDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user, hasRole } = useAuth();
  const toast = useToast();
  const [patient, setPatient] = useState(null);
  const [appointments, setAppointments] = useState([]);
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [openRecord, setOpenRecord] = useState(null);

  const canEdit = hasRole('ADMIN', 'RECEPTIONIST');
  const canSeeRecords = hasRole('ADMIN', 'DOCTOR');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [p, appts, recs] = await Promise.all([
        patientService.get(id),
        appointmentService.list({ patientId: id }),
        canSeeRecords ? medicalRecordService.byPatient(id) : Promise.resolve([]),
      ]);
      setPatient(p);
      setAppointments(appts);
      setRecords(recs);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [id, canSeeRecords]);

  useEffect(() => {
    load();
  }, [load]);

  const remove = async () => {
    setDeleting(true);
    try {
      await patientService.remove(id);
      toast.success(`${patient.fullName} was deleted.`);
      navigate('/patients');
    } catch (err) {
      toast.error(getErrorMessage(err));
      setConfirmDelete(false);
    } finally {
      setDeleting(false);
    }
  };

  if (loading && !patient) return <Spinner label="Loading patient..." />;
  if (error) return <ErrorState message={error} onRetry={load} />;
  if (!patient) return null;

  const canEditRecord = (r) => hasRole('ADMIN') || (hasRole('DOCTOR') && r.doctorId === user.doctorId);

  return (
    <>
      <PageHeader
        title={patient.fullName}
        subtitle={`Patient ID #${patient.id} · registered ${formatDate(patient.registrationDate)}`}
        actions={
          <>
            <Link to="/patients" className="btn btn-outline"><Icon name="back" size={16} /> Patients</Link>
            {canEdit && (
              <>
                <Link to={`/patients/${id}/edit`} className="btn btn-outline"><Icon name="edit" size={16} /> Edit</Link>
                <Link to={`/appointments/book?patientId=${id}`} className="btn btn-primary"><Icon name="calendar" size={16} /> Book appointment</Link>
              </>
            )}
            {hasRole('ADMIN') && (
              <button type="button" className="btn btn-danger-outline" onClick={() => setConfirmDelete(true)}>
                <Icon name="trash" size={16} /> Delete
              </button>
            )}
          </>
        }
      />

      <div className="details-grid">
        <section className="card profile-card">
          <div className="profile-head">
            <span className="avatar avatar-lg">{initials(patient.fullName)}</span>
            <div>
              <h2>{patient.fullName}</h2>
              <p className="text-muted">{patient.age} years · {titleCase(patient.gender)}</p>
            </div>
          </div>
          <dl className="info-list">
            <div><dt>Date of birth</dt><dd>{formatDate(patient.dateOfBirth)}</dd></div>
            <div><dt>Phone</dt><dd>{patient.phone}</dd></div>
            <div><dt>Email</dt><dd>{patient.email || '—'}</dd></div>
            <div><dt>Blood group</dt><dd>{patient.bloodGroup || '—'}</dd></div>
            <div><dt>Address</dt><dd>{patient.address || '—'}</dd></div>
          </dl>
        </section>

        <section className="card">
          <div className="card-header">
            <h2>Appointments ({appointments.length})</h2>
          </div>
          {appointments.length === 0 ? (
            <EmptyState icon="calendar" title="No appointments" message="This patient has no appointments yet." />
          ) : (
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr><th>Date</th><th>Time</th><th>Doctor</th><th>Reason</th><th>Status</th></tr>
                </thead>
                <tbody>
                  {appointments.map((a) => (
                    <tr key={a.id}>
                      <td>{formatDate(a.appointmentDate)}</td>
                      <td>{formatTime(a.startTime)}</td>
                      <td>{a.doctorName}<small className="cell-sub">{a.specialization}</small></td>
                      <td>{a.reason || '—'}</td>
                      <td><StatusBadge status={a.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>

      {canSeeRecords && (
        <section className="card">
          <div className="card-header">
            <h2>Medical history ({records.length})</h2>
          </div>
          {records.length === 0 ? (
            <EmptyState icon="record" title="No medical records" message="Records written by doctors after each visit appear here." />
          ) : (
            <ol className="timeline">
              {records.map((r) => (
                <li key={r.id}>
                  <div className="timeline-date">{formatDate(r.visitDate)}</div>
                  <div className="timeline-body">
                    <strong>{r.diagnosis}</strong>
                    <p className="text-muted">{r.doctorName} · {r.specialization}</p>
                    <p>{r.symptoms}</p>
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => setOpenRecord(r)}>
                      View full record
                    </button>
                  </div>
                </li>
              ))}
            </ol>
          )}
        </section>
      )}

      {confirmDelete && (
        <ConfirmDialog
          title="Delete patient"
          message={`Delete ${patient.fullName}? This is only possible when the patient has no appointments or medical records.`}
          confirmLabel="Delete patient"
          busy={deleting}
          onConfirm={remove}
          onCancel={() => setConfirmDelete(false)}
        />
      )}
      {openRecord && (
        <MedicalRecordModal
          mode="view"
          record={openRecord}
          canEdit={canEditRecord(openRecord)}
          onClose={() => setOpenRecord(null)}
          onSaved={() => {
            setOpenRecord(null);
            load();
          }}
        />
      )}
    </>
  );
}
