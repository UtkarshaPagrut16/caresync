import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import FormField from '../components/FormField.jsx';
import Modal from '../components/Modal.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import SlotPicker from '../components/SlotPicker.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import Icon from '../components/Icon.jsx';
import { doctorService } from '../services/doctorService.js';
import { availabilityService } from '../services/availabilityService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { validateAvailability } from '../utils/validators.js';
import { DAYS_OF_WEEK, SLOT_DURATIONS } from '../utils/constants.js';
import { formatDate, formatTime, titleCase, todayISO } from '../utils/formatters.js';

/**
 * Weekly schedule per doctor + a live preview of bookable slots for any date.
 * Admin manages every doctor, a doctor manages their own schedule, the receptionist can view.
 */
export default function AvailabilityPage() {
  const { user, hasRole } = useAuth();
  const toast = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const isDoctor = hasRole('DOCTOR');

  const [doctors, setDoctors] = useState([]);
  const [doctorId, setDoctorId] = useState(isDoctor ? String(user.doctorId) : searchParams.get('doctorId') || '');
  const [schedule, setSchedule] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [editing, setEditing] = useState(null); // { id?, dayOfWeek, startTime, endTime, slotDurationMinutes, active }
  const [formErrors, setFormErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const [toDelete, setToDelete] = useState(null);
  const [previewDate, setPreviewDate] = useState(todayISO());
  const [preview, setPreview] = useState(null);

  const canManage = hasRole('ADMIN') || (isDoctor && String(user.doctorId) === String(doctorId));

  useEffect(() => {
    doctorService
      .list()
      .then((list) => {
        setDoctors(list);
        if (!doctorId && list.length) setDoctorId(String(list[0].id));
      })
      .catch((err) => setError(getErrorMessage(err)));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const loadSchedule = useCallback(async () => {
    if (!doctorId) return;
    setLoading(true);
    setError('');
    try {
      setSchedule(await availabilityService.listByDoctor(doctorId));
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [doctorId]);

  const loadPreview = useCallback(async () => {
    if (!doctorId || !previewDate) return;
    try {
      setPreview(await availabilityService.slots(doctorId, previewDate));
    } catch (err) {
      setPreview(null);
      toast.error(getErrorMessage(err));
    }
  }, [doctorId, previewDate, toast]);

  useEffect(() => {
    loadSchedule();
  }, [loadSchedule]);

  useEffect(() => {
    loadPreview();
  }, [loadPreview]);

  const selectDoctor = (value) => {
    setDoctorId(value);
    setSearchParams(value ? { doctorId: value } : {});
  };

  const openNew = (day) =>
    setEditing({ dayOfWeek: day, startTime: '09:00', endTime: '17:00', slotDurationMinutes: '30', active: true });

  const openEdit = (s) =>
    setEditing({
      id: s.id,
      dayOfWeek: s.dayOfWeek,
      startTime: s.startTime,
      endTime: s.endTime,
      slotDurationMinutes: String(s.slotDurationMinutes),
      active: s.active,
    });

  const changeForm = (e) => {
    const { name, value, type, checked } = e.target;
    setEditing((v) => ({ ...v, [name]: type === 'checkbox' ? checked : value }));
    setFormErrors((er) => ({ ...er, [name]: undefined }));
  };

  const save = async (e) => {
    e.preventDefault();
    const clientErrors = validateAvailability(editing);
    setFormErrors(clientErrors);
    if (Object.keys(clientErrors).length) return;
    const payload = {
      doctorId: Number(doctorId),
      dayOfWeek: editing.dayOfWeek,
      startTime: editing.startTime,
      endTime: editing.endTime,
      slotDurationMinutes: Number(editing.slotDurationMinutes),
      active: editing.active,
    };
    setSaving(true);
    try {
      if (editing.id) await availabilityService.update(editing.id, payload);
      else await availabilityService.create(payload);
      toast.success(`${titleCase(editing.dayOfWeek)} schedule saved.`);
      setEditing(null);
      loadSchedule();
      loadPreview();
    } catch (err) {
      setFormErrors(getFieldErrors(err));
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const remove = async () => {
    setSaving(true);
    try {
      await availabilityService.remove(toDelete.id);
      toast.success(`${titleCase(toDelete.dayOfWeek)} removed from the schedule.`);
      setToDelete(null);
      loadSchedule();
      loadPreview();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const byDay = Object.fromEntries(schedule.map((s) => [s.dayOfWeek, s]));
  const selectedDoctor = doctors.find((d) => String(d.id) === String(doctorId));

  return (
    <>
      <PageHeader
        title="Doctor availability"
        subtitle={isDoctor ? 'Your weekly working hours and appointment slots' : 'Working days, hours and slot length for each doctor'}
      />

      {!isDoctor && (
        <div className="card toolbar-card">
          <FormField as="select" label="Doctor" name="doctorId" value={doctorId} onChange={(e) => selectDoctor(e.target.value)}>
            {doctors.length === 0 && <option value="">No doctors yet</option>}
            {doctors.map((d) => (
              <option key={d.id} value={d.id}>{d.fullName} — {d.specialization}{d.active ? '' : ' (inactive)'}</option>
            ))}
          </FormField>
          {!canManage && <p className="text-muted">View only — the administrator or the doctor can change schedules.</p>}
        </div>
      )}

      {error && <ErrorState message={error} onRetry={loadSchedule} />}
      {!doctorId && !error && <EmptyState icon="doctor" title="No doctor selected" message="Add a doctor first, then set their schedule." />}

      {doctorId && (
        <div className="details-grid wide-first">
          <section className="card">
            <div className="card-header">
              <h2>Weekly schedule {selectedDoctor && <small className="text-muted">· {selectedDoctor.fullName}</small>}</h2>
            </div>
            {loading ? (
              <Spinner label="Loading schedule..." />
            ) : (
              <div className="table-wrap">
              <table className="table schedule-table">
                <thead>
                  <tr><th>Day</th><th>Hours</th><th>Slot</th><th>Status</th>{canManage && <th className="actions-col">Actions</th>}</tr>
                </thead>
                <tbody>
                  {DAYS_OF_WEEK.map((day) => {
                    const s = byDay[day];
                    return (
                      <tr key={day}>
                        <th scope="row">{titleCase(day)}</th>
                        <td className="nowrap">{s ? `${formatTime(s.startTime)} – ${formatTime(s.endTime)}` : <span className="text-muted">Not working</span>}</td>
                        <td className="nowrap">{s ? `${s.slotDurationMinutes} min (${s.slotsPerDay}/day)` : '—'}</td>
                        <td>{s ? <StatusBadge status={s.active ? 'ACTIVE' : 'INACTIVE'} label={s.active ? 'Working' : 'Paused'} /> : '—'}</td>
                        {canManage && (
                          <td className="actions-col">
                            <div className="row-actions">
                              {s ? (
                                <>
                                  <button type="button" className="icon-btn" title="Edit" aria-label={`Edit ${titleCase(day)}`} onClick={() => openEdit(s)}><Icon name="edit" size={16} /></button>
                                  <button type="button" className="icon-btn icon-danger" title="Remove" aria-label={`Remove ${titleCase(day)}`} onClick={() => setToDelete(s)}><Icon name="trash" size={16} /></button>
                                </>
                              ) : (
                                <button type="button" className="btn btn-outline btn-xs" onClick={() => openNew(day)}><Icon name="plus" size={14} /> Add</button>
                              )}
                            </div>
                          </td>
                        )}
                      </tr>
                    );
                  })}
                </tbody>
              </table>
              </div>
            )}
          </section>

          <section className="card">
            <div className="card-header"><h2>Slots on a date</h2></div>
            <FormField label="Date" name="previewDate" type="date" value={previewDate} onChange={(e) => setPreviewDate(e.target.value)} />
            {preview && !preview.working && <div className="alert alert-warning">{preview.message}</div>}
            {preview && preview.working && (
              <>
                <p className="text-muted">{formatDate(preview.date)} · {preview.message}</p>
                <SlotPicker slots={preview.slots} readOnly />
              </>
            )}
          </section>
        </div>
      )}

      {editing && (
        <Modal
          title={editing.id ? `Edit ${titleCase(editing.dayOfWeek)}` : `Add working day`}
          onClose={() => !saving && setEditing(null)}
          footer={
            <>
              <button type="button" className="btn btn-outline" onClick={() => setEditing(null)} disabled={saving}>Cancel</button>
              <button type="submit" form="availability-form" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save schedule'}</button>
            </>
          }
        >
          <form id="availability-form" onSubmit={save} noValidate>
            <FormField as="select" label="Day of week" name="dayOfWeek" required value={editing.dayOfWeek} error={formErrors.dayOfWeek} onChange={changeForm}>
              {DAYS_OF_WEEK.map((d) => (
                <option key={d} value={d} disabled={!editing.id && Boolean(byDay[d])}>{titleCase(d)}</option>
              ))}
            </FormField>
            <div className="form-grid">
              <FormField label="Start time" name="startTime" type="time" required value={editing.startTime} error={formErrors.startTime} onChange={changeForm} />
              <FormField label="End time" name="endTime" type="time" required value={editing.endTime} error={formErrors.endTime} onChange={changeForm} />
            </div>
            <FormField as="select" label="Appointment duration" name="slotDurationMinutes" required value={editing.slotDurationMinutes} error={formErrors.slotDurationMinutes} onChange={changeForm}>
              {SLOT_DURATIONS.map((m) => (
                <option key={m} value={m}>{m} minutes</option>
              ))}
            </FormField>
            <label className="checkbox">
              <input type="checkbox" name="active" checked={editing.active} onChange={changeForm} />
              <span>Working on this day (untick to pause without deleting)</span>
            </label>
          </form>
        </Modal>
      )}
      {toDelete && (
        <ConfirmDialog
          title="Remove working day"
          message={`Remove ${titleCase(toDelete.dayOfWeek)} from the schedule? Existing appointments stay, but no new bookings can be made on ${titleCase(toDelete.dayOfWeek)}s.`}
          confirmLabel="Remove"
          busy={saving}
          onConfirm={remove}
          onCancel={() => setToDelete(null)}
        />
      )}
    </>
  );
}
