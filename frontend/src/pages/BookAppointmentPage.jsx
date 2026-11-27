import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import FormField from '../components/FormField.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import SlotPicker from '../components/SlotPicker.jsx';
import Icon from '../components/Icon.jsx';
import { patientService } from '../services/patientService.js';
import { doctorService } from '../services/doctorService.js';
import { availabilityService } from '../services/availabilityService.js';
import { appointmentService } from '../services/appointmentService.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { formatCurrency, formatDate, formatTime, todayISO } from '../utils/formatters.js';

/**
 * Book Appointment (/appointments/book) and Reschedule (/appointments/:id/reschedule).
 * The time is chosen from the slots API, so only free slots inside working hours can be picked.
 * The backend re-checks everything (conflicts, hours, past time) when saving.
 */
export default function BookAppointmentPage() {
  const { id } = useParams();
  const isReschedule = Boolean(id);
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const toast = useToast();

  const [patients, setPatients] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [original, setOriginal] = useState(null);
  const [patientFilter, setPatientFilter] = useState('');
  const [values, setValues] = useState({
    patientId: searchParams.get('patientId') || '',
    doctorId: searchParams.get('doctorId') || '',
    appointmentDate: todayISO(),
    startTime: '',
    reason: '',
  });
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [slots, setSlots] = useState(null);
  const [slotsLoading, setSlotsLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  // Load patients, active doctors and (for reschedule) the appointment being moved.
  useEffect(() => {
    const tasks = [patientService.list(), doctorService.list({ active: true })];
    if (isReschedule) tasks.push(appointmentService.get(id));
    Promise.all(tasks)
      .then(([p, d, appt]) => {
        setPatients(p);
        setDoctors(d);
        if (appt) {
          if (appt.status === 'COMPLETED' || appt.status === 'CANCELLED') {
            setLoadError(`This appointment is ${appt.status.toLowerCase()} and cannot be rescheduled.`);
            return;
          }
          setOriginal(appt);
          setValues({
            patientId: String(appt.patientId),
            doctorId: String(appt.doctorId),
            appointmentDate: appt.appointmentDate < todayISO() ? todayISO() : appt.appointmentDate,
            startTime: '',
            reason: appt.reason || '',
          });
        }
      })
      .catch((err) => setLoadError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [id, isReschedule]);

  const loadSlots = useCallback(async () => {
    if (!values.doctorId || !values.appointmentDate) {
      setSlots(null);
      return;
    }
    setSlotsLoading(true);
    try {
      const result = await availabilityService.slots(values.doctorId, values.appointmentDate, isReschedule ? id : undefined);
      setSlots(result);
    } catch (err) {
      setSlots(null);
      toast.error(getErrorMessage(err));
    } finally {
      setSlotsLoading(false);
    }
  }, [values.doctorId, values.appointmentDate, isReschedule, id, toast]);

  useEffect(() => {
    loadSlots();
  }, [loadSlots]);

  const filteredPatients = useMemo(() => {
    const q = patientFilter.trim().toLowerCase();
    if (!q) return patients;
    return patients.filter((p) => p.fullName.toLowerCase().includes(q) || p.phone.includes(q) || String(p.id) === values.patientId);
  }, [patients, patientFilter, values.patientId]);

  const selectedDoctor = doctors.find((d) => String(d.id) === String(values.doctorId));
  const selectedPatient = patients.find((p) => String(p.id) === String(values.patientId));

  const change = (e) => {
    const { name, value } = e.target;
    setValues((v) => ({ ...v, [name]: value, ...(name === 'doctorId' || name === 'appointmentDate' ? { startTime: '' } : {}) }));
    setErrors((er) => ({ ...er, [name]: undefined }));
  };

  const submit = async (e) => {
    e.preventDefault();
    const clientErrors = {};
    if (!values.patientId) clientErrors.patientId = 'Select a patient';
    if (!values.doctorId) clientErrors.doctorId = 'Select a doctor';
    if (!values.appointmentDate) clientErrors.appointmentDate = 'Select a date';
    else if (values.appointmentDate < todayISO()) clientErrors.appointmentDate = 'Date cannot be in the past';
    if (!values.startTime) clientErrors.startTime = 'Select an available time slot';
    setErrors(clientErrors);
    if (Object.keys(clientErrors).length) return;

    const payload = {
      patientId: Number(values.patientId),
      doctorId: Number(values.doctorId),
      appointmentDate: values.appointmentDate,
      startTime: values.startTime,
      reason: values.reason.trim() || null,
    };
    setSaving(true);
    try {
      const saved = isReschedule ? await appointmentService.reschedule(id, payload) : await appointmentService.book(payload);
      toast.success(
        `${isReschedule ? 'Rescheduled' : 'Booked'}: ${saved.patientName} with ${saved.doctorName} on ${formatDate(saved.appointmentDate)} at ${formatTime(saved.startTime)}.`
      );
      navigate('/appointments');
    } catch (err) {
      setErrors(getFieldErrors(err));
      toast.error(getErrorMessage(err));
      if (err?.response?.status === 409) {
        setValues((v) => ({ ...v, startTime: '' }));
        loadSlots(); // someone else may have taken the slot: refresh
      }
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <Spinner label="Loading booking form..." />;
  if (loadError) return <ErrorState message={loadError} />;

  return (
    <>
      <PageHeader
        title={isReschedule ? 'Reschedule appointment' : 'Book appointment'}
        subtitle={
          isReschedule && original
            ? `Currently ${formatDate(original.appointmentDate)} at ${formatTime(original.startTime)} with ${original.doctorName}`
            : 'Choose patient, doctor, date and a free time slot'
        }
        actions={<Link to="/appointments" className="btn btn-outline"><Icon name="back" size={16} /> Appointments</Link>}
      />

      <form className="booking-layout" onSubmit={submit} noValidate>
        <section className="card">
          <h2 className="form-section-title">1. Patient</h2>
          {isReschedule ? (
            <p className="info-box"><strong>{original?.patientName}</strong> · {original?.patientPhone}</p>
          ) : patients.length === 0 ? (
            <p className="info-box">No patients registered yet. <Link to="/patients/new" className="link">Register a patient</Link> first.</p>
          ) : (
            <>
              <FormField label="Find patient" name="patientFilter" type="search" placeholder="Type name or phone" value={patientFilter} onChange={(e) => setPatientFilter(e.target.value)} />
              <FormField as="select" label="Patient" name="patientId" required value={values.patientId} error={errors.patientId} onChange={change}>
                <option value="">Select patient ({filteredPatients.length})</option>
                {filteredPatients.map((p) => (
                  <option key={p.id} value={p.id}>{p.fullName} — {p.phone}</option>
                ))}
              </FormField>
              <p className="field-hint">Patient not listed? <Link to="/patients/new" className="link">Register new patient</Link></p>
            </>
          )}

          <h2 className="form-section-title">2. Doctor and date</h2>
          <FormField as="select" label="Doctor" name="doctorId" required value={values.doctorId} error={errors.doctorId} onChange={change}>
            <option value="">Select doctor</option>
            {doctors.map((d) => (
              <option key={d.id} value={d.id}>{d.fullName} — {d.specialization}</option>
            ))}
          </FormField>
          {selectedDoctor && (
            <p className="info-box">
              {selectedDoctor.qualification} · {selectedDoctor.experienceYears} yrs experience · Fee {formatCurrency(selectedDoctor.consultationFee)}
            </p>
          )}
          <FormField label="Date" name="appointmentDate" type="date" required min={todayISO()} value={values.appointmentDate} error={errors.appointmentDate} onChange={change} />
          <FormField as="textarea" rows={2} label="Reason for visit" name="reason" maxLength={255} value={values.reason} error={errors.reason} onChange={change} />
        </section>

        <section className="card">
          <h2 className="form-section-title">3. Time slot</h2>
          {!values.doctorId && <p className="text-muted">Select a doctor to see available slots.</p>}
          {slotsLoading && <Spinner label="Checking availability..." />}
          {!slotsLoading && slots && !slots.working && <div className="alert alert-warning">{slots.message}</div>}
          {!slotsLoading && slots && slots.working && (
            <>
              <p className="text-muted">
                {formatDate(slots.date)}: {formatTime(slots.workStart)} – {formatTime(slots.workEnd)}, {slots.slotDurationMinutes}-minute slots. {slots.message}
              </p>
              <SlotPicker slots={slots.slots} selected={values.startTime} onSelect={(t) => { setValues((v) => ({ ...v, startTime: t })); setErrors((er) => ({ ...er, startTime: undefined })); }} />
              <div className="slot-legend">
                <span><i className="slot-dot available" /> Available</span>
                <span><i className="slot-dot booked" /> Booked</span>
                <span><i className="slot-dot past" /> Past</span>
              </div>
            </>
          )}
          {errors.startTime && <p className="field-error">{errors.startTime}</p>}

          <div className="booking-summary">
            <h3>Summary</h3>
            <dl className="info-list">
              <div><dt>Patient</dt><dd>{selectedPatient?.fullName || original?.patientName || '—'}</dd></div>
              <div><dt>Doctor</dt><dd>{selectedDoctor?.fullName || '—'}</dd></div>
              <div><dt>Date</dt><dd>{values.appointmentDate ? formatDate(values.appointmentDate) : '—'}</dd></div>
              <div><dt>Time</dt><dd>{values.startTime ? formatTime(values.startTime) : '—'}</dd></div>
            </dl>
            <button type="submit" className="btn btn-primary btn-block" disabled={saving}>
              {saving ? 'Saving...' : isReschedule ? 'Confirm new time' : 'Book appointment'}
            </button>
          </div>
        </section>
      </form>
    </>
  );
}
