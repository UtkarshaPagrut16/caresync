import { useCallback, useEffect, useState } from 'react';
import PageHeader from '../components/PageHeader.jsx';
import FormField from '../components/FormField.jsx';
import Modal from '../components/Modal.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import Icon from '../components/Icon.jsx';
import { userService } from '../services/userService.js';
import { doctorService } from '../services/doctorService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { validateNewUser, PATTERNS, MESSAGES } from '../utils/validators.js';
import { ROLE_LABELS } from '../utils/constants.js';
import { formatDate } from '../utils/formatters.js';

const NEW_USER = { fullName: '', email: '', password: '', role: 'RECEPTIONIST', doctorId: '' };

/** Admin only: create accounts, approve registrations, change roles, link doctor profiles, delete. */
export default function UserManagementPage() {
  const { user: me } = useAuth();
  const toast = useToast();
  const [users, setUsers] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filter, setFilter] = useState('ALL');
  const [form, setForm] = useState(null); // { mode: 'create' | 'edit', values, id? }
  const [formErrors, setFormErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const [toDelete, setToDelete] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [u, d] = await Promise.all([userService.list(), doctorService.list()]);
      setUsers(u);
      setDoctors(d);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const pendingCount = users.filter((u) => !u.active).length;
  const visible = users.filter((u) => filter === 'ALL' || (filter === 'PENDING' ? !u.active : u.role === filter));

  /** Doctor profiles not linked to another account (plus the one this user already has). */
  const linkableDoctors = (currentDoctorId) =>
    doctors.filter((d) => !d.hasUserAccount || d.id === currentDoctorId);

  const openCreate = () => {
    setFormErrors({});
    setForm({ mode: 'create', values: { ...NEW_USER } });
  };

  const openEdit = (u, approve = false) => {
    setFormErrors({});
    setForm({
      mode: 'edit',
      id: u.id,
      email: u.email,
      currentDoctorId: u.doctorId,
      values: { fullName: u.fullName, role: u.role, doctorId: u.doctorId ? String(u.doctorId) : '', active: approve ? true : u.active },
    });
  };

  const change = (e) => {
    const { name, value, type, checked } = e.target;
    setForm((f) => ({ ...f, values: { ...f.values, [name]: type === 'checkbox' ? checked : value } }));
    setFormErrors((er) => ({ ...er, [name]: undefined }));
  };

  const save = async (e) => {
    e.preventDefault();
    const v = form.values;
    let clientErrors = {};
    if (form.mode === 'create') {
      clientErrors = validateNewUser(v);
    } else {
      if (!v.fullName.trim()) clientErrors.fullName = MESSAGES.required;
      else if (!PATTERNS.personName.test(v.fullName.trim())) clientErrors.fullName = MESSAGES.personName;
      if (v.role === 'DOCTOR' && v.active && !v.doctorId) clientErrors.doctorId = 'Select the doctor profile for this account';
    }
    setFormErrors(clientErrors);
    if (Object.keys(clientErrors).length) return;

    const doctorId = v.role === 'DOCTOR' && v.doctorId ? Number(v.doctorId) : null;
    setSaving(true);
    try {
      if (form.mode === 'create') {
        await userService.create({ fullName: v.fullName.trim(), email: v.email.trim(), password: v.password, role: v.role, doctorId });
        toast.success(`Account created for ${v.fullName.trim()}.`);
      } else {
        await userService.update(form.id, { fullName: v.fullName.trim(), role: v.role, doctorId, active: v.active });
        toast.success('Account updated.');
      }
      setForm(null);
      load();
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
      await userService.remove(toDelete.id);
      toast.success(`${toDelete.fullName}'s account was deleted.`);
      setToDelete(null);
      load();
    } catch (err) {
      toast.error(getErrorMessage(err));
      setToDelete(null);
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <PageHeader
        title="User management"
        subtitle="Staff accounts, roles and registration approvals"
        actions={<button type="button" className="btn btn-primary" onClick={openCreate}><Icon name="plus" size={16} /> Add user</button>}
      />

      {pendingCount > 0 && (
        <div className="alert alert-warning">
          {pendingCount} account(s) are waiting for approval.{' '}
          <button type="button" className="link-btn" onClick={() => setFilter('PENDING')}>Show pending</button>
        </div>
      )}

      <div className="card">
        <div className="tabs" role="tablist">
          {['ALL', 'PENDING', 'ADMIN', 'RECEPTIONIST', 'DOCTOR'].map((f) => (
            <button key={f} type="button" role="tab" aria-selected={filter === f} className={`tab ${filter === f ? 'active' : ''}`} onClick={() => setFilter(f)}>
              {f === 'ALL' ? 'All' : f === 'PENDING' ? 'Pending / inactive' : ROLE_LABELS[f]}
            </button>
          ))}
        </div>

        {error && <ErrorState message={error} onRetry={load} />}
        {loading && <Spinner label="Loading users..." />}
        {!loading && !error && visible.length === 0 && <EmptyState icon="users" title="No users in this view" />}

        {!loading && visible.length > 0 && (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr><th>Name</th><th>Email</th><th>Role</th><th>Doctor profile</th><th>Status</th><th>Created</th><th className="actions-col">Actions</th></tr>
              </thead>
              <tbody>
                {visible.map((u) => {
                  const isMe = u.id === me.id;
                  return (
                    <tr key={u.id}>
                      <td><strong>{u.fullName}</strong>{isMe && <small className="cell-sub">You</small>}</td>
                      <td>{u.email}</td>
                      <td>{ROLE_LABELS[u.role]}</td>
                      <td>{u.role === 'DOCTOR' ? u.doctorName || <span className="text-warning">Not linked</span> : '—'}</td>
                      <td><StatusBadge status={u.active ? 'ACTIVE' : 'PENDING'} label={u.active ? 'Active' : 'Inactive / pending'} /></td>
                      <td>{formatDate(u.createdAt?.slice(0, 10))}</td>
                      <td className="actions-col">
                        <div className="row-actions">
                          {!u.active && (
                            <button type="button" className="btn btn-primary btn-xs" onClick={() => openEdit(u, true)}>
                              <Icon name="check" size={14} /> Approve
                            </button>
                          )}
                          <button type="button" className="icon-btn" title="Edit" aria-label={`Edit ${u.fullName}`} onClick={() => openEdit(u)}><Icon name="edit" size={16} /></button>
                          {!isMe && (
                            <button type="button" className="icon-btn icon-danger" title="Delete" aria-label={`Delete ${u.fullName}`} onClick={() => setToDelete(u)}><Icon name="trash" size={16} /></button>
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

      {form && (
        <Modal
          title={form.mode === 'create' ? 'Add user' : `Edit ${form.email}`}
          onClose={() => !saving && setForm(null)}
          footer={
            <>
              <button type="button" className="btn btn-outline" onClick={() => setForm(null)} disabled={saving}>Cancel</button>
              <button type="submit" form="user-form" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save'}</button>
            </>
          }
        >
          <form id="user-form" onSubmit={save} noValidate>
            <FormField label="Full name" name="fullName" required value={form.values.fullName} error={formErrors.fullName} onChange={change} />
            {form.mode === 'create' && (
              <>
                <FormField label="Email" name="email" type="email" required value={form.values.email} error={formErrors.email} onChange={change} />
                <FormField label="Temporary password" name="password" type="password" required autoComplete="new-password" value={form.values.password} error={formErrors.password} onChange={change} hint="The user can change it on the Profile page" />
              </>
            )}
            <FormField
              as="select"
              label="Role"
              name="role"
              required
              value={form.values.role}
              error={formErrors.role}
              onChange={change}
              disabled={form.mode === 'edit' && form.id === me.id}
            >
              <option value="ADMIN">Administrator</option>
              <option value="RECEPTIONIST">Receptionist</option>
              <option value="DOCTOR">Doctor</option>
            </FormField>
            {form.values.role === 'DOCTOR' && (
              <FormField as="select" label="Linked doctor profile" name="doctorId" required value={form.values.doctorId} error={formErrors.doctorId} onChange={change} hint="A doctor account sees only this doctor's appointments and patients">
                <option value="">Select doctor profile</option>
                {linkableDoctors(form.currentDoctorId).map((d) => (
                  <option key={d.id} value={d.id}>{d.fullName} — {d.specialization}</option>
                ))}
              </FormField>
            )}
            {form.mode === 'edit' && form.id !== me.id && (
              <label className="checkbox">
                <input type="checkbox" name="active" checked={form.values.active} onChange={change} />
                <span>Account active (can log in)</span>
              </label>
            )}
          </form>
        </Modal>
      )}
      {toDelete && (
        <ConfirmDialog
          title="Delete user"
          message={`Delete the account of ${toDelete.fullName} (${toDelete.email})? They will no longer be able to log in. Patient and medical data is not affected.`}
          confirmLabel="Delete account"
          busy={saving}
          onConfirm={remove}
          onCancel={() => setToDelete(null)}
        />
      )}
    </>
  );
}
