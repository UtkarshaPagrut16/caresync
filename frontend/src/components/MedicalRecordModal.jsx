import { useEffect, useState } from 'react';
import Modal from './Modal.jsx';
import FormField from './FormField.jsx';
import Spinner from './Spinner.jsx';
import { medicalRecordService } from '../services/medicalRecordService.js';
import { appointmentService } from '../services/appointmentService.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { validateMedicalRecord } from '../utils/validators.js';
import { formatDate, formatDateTime, formatTime } from '../utils/formatters.js';

const EMPTY = { symptoms: '', diagnosis: '', prescription: '', doctorNotes: '' };

/**
 * One dialog for three jobs:
 *  mode="create": pick an appointment that still needs a record (or receive appointmentId), then fill the form;
 *  mode="view":   read-only view of a record, with an Edit button when canEdit;
 *  mode="edit":   edit an existing record.
 * onSaved(record) is called after a successful save.
 */
export default function MedicalRecordModal({ mode: initialMode, record, appointment, canEdit, onClose, onSaved }) {
  const toast = useToast();
  const [mode, setMode] = useState(initialMode);
  const [values, setValues] = useState(record ? pick(record) : EMPTY);
  const [errors, setErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const [pending, setPending] = useState([]);
  const [loadingPending, setLoadingPending] = useState(false);
  const [appointmentId, setAppointmentId] = useState(appointment?.id ? String(appointment.id) : '');

  useEffect(() => {
    if (initialMode !== 'create' || appointment) return;
    setLoadingPending(true);
    appointmentService
      .list({ recordPending: true })
      .then(setPending)
      .catch((err) => toast.error(getErrorMessage(err)))
      .finally(() => setLoadingPending(false));
  }, [initialMode, appointment, toast]);

  const change = (e) => {
    const { name, value } = e.target;
    setValues((v) => ({ ...v, [name]: value }));
    setErrors((er) => ({ ...er, [name]: undefined }));
  };

  const submit = async (e) => {
    e.preventDefault();
    const clientErrors = validateMedicalRecord(values);
    if (mode === 'create' && !appointmentId) clientErrors.appointmentId = 'Select the appointment (visit) for this record';
    setErrors(clientErrors);
    if (Object.keys(clientErrors).length) return;

    setSaving(true);
    try {
      const saved =
        mode === 'create'
          ? await medicalRecordService.create({ ...values, appointmentId: Number(appointmentId) })
          : await medicalRecordService.update(record.id, values);
      toast.success(mode === 'create' ? 'Medical record saved. Appointment marked as completed.' : 'Medical record updated.');
      onSaved(saved);
    } catch (err) {
      setErrors(getFieldErrors(err));
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  if (mode === 'view') {
    return (
      <Modal
        title="Medical record"
        onClose={onClose}
        size="lg"
        footer={
          <>
            <button type="button" className="btn btn-outline" onClick={onClose}>
              Close
            </button>
            {canEdit && (
              <button type="button" className="btn btn-primary" onClick={() => setMode('edit')}>
                Edit record
              </button>
            )}
          </>
        }
      >
        <div className="record-meta">
          <div><span>Patient</span><strong>{record.patientName}</strong></div>
          <div><span>Doctor</span><strong>{record.doctorName}</strong></div>
          <div><span>Visit</span><strong>{formatDate(record.visitDate)}, {formatTime(record.appointmentTime)}</strong></div>
          <div><span>Last updated</span><strong>{formatDateTime(record.updatedAt)}</strong></div>
        </div>
        <RecordSection title="Symptoms" text={record.symptoms} />
        <RecordSection title="Diagnosis" text={record.diagnosis} />
        <RecordSection title="Prescription" text={record.prescription} />
        <RecordSection title="Doctor's notes" text={record.doctorNotes} />
      </Modal>
    );
  }

  return (
    <Modal
      title={mode === 'create' ? 'New medical record' : 'Edit medical record'}
      onClose={saving ? () => {} : onClose}
      size="lg"
      footer={
        <>
          <button type="button" className="btn btn-outline" onClick={onClose} disabled={saving}>
            Cancel
          </button>
          <button type="submit" form="medical-record-form" className="btn btn-primary" disabled={saving}>
            {saving ? 'Saving...' : 'Save record'}
          </button>
        </>
      }
    >
      <form id="medical-record-form" onSubmit={submit} noValidate>
        {mode === 'create' && appointment && (
          <p className="info-box">
            Visit of <strong>{appointment.patientName}</strong> with {appointment.doctorName} on{' '}
            {formatDate(appointment.appointmentDate)} at {formatTime(appointment.startTime)}
          </p>
        )}
        {mode === 'create' && !appointment && (
          loadingPending ? (
            <Spinner label="Loading visits without a record..." />
          ) : (
            <FormField
              as="select"
              label="Appointment (visit)"
              name="appointmentId"
              required
              value={appointmentId}
              error={errors.appointmentId}
              hint={pending.length === 0 ? 'No past or today\'s visits are waiting for a record.' : undefined}
              onChange={(e) => {
                setAppointmentId(e.target.value);
                setErrors((er) => ({ ...er, appointmentId: undefined }));
              }}
            >
              <option value="">Select a visit</option>
              {pending.map((a) => (
                <option key={a.id} value={a.id}>
                  {formatDate(a.appointmentDate)} {formatTime(a.startTime)} — {a.patientName} ({a.doctorName})
                </option>
              ))}
            </FormField>
          )
        )}
        {mode === 'edit' && (
          <p className="info-box">
            {record.patientName} · {record.doctorName} · {formatDate(record.visitDate)}
          </p>
        )}
        <FormField as="textarea" rows={3} label="Symptoms" name="symptoms" required value={values.symptoms} error={errors.symptoms} onChange={change} maxLength={2000} />
        <FormField label="Diagnosis" name="diagnosis" required value={values.diagnosis} error={errors.diagnosis} onChange={change} maxLength={500} hint="Entered by the treating doctor. CareSync never suggests a diagnosis." />
        <FormField as="textarea" rows={3} label="Prescription" name="prescription" value={values.prescription} error={errors.prescription} onChange={change} maxLength={2000} />
        <FormField as="textarea" rows={3} label="Doctor's notes" name="doctorNotes" value={values.doctorNotes} error={errors.doctorNotes} onChange={change} maxLength={2000} />
      </form>
    </Modal>
  );
}

function pick(record) {
  return {
    symptoms: record.symptoms || '',
    diagnosis: record.diagnosis || '',
    prescription: record.prescription || '',
    doctorNotes: record.doctorNotes || '',
  };
}

function RecordSection({ title, text }) {
  return (
    <section className="record-section">
      <h3>{title}</h3>
      <p>{text || <span className="text-muted">Not recorded</span>}</p>
    </section>
  );
}
