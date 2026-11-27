import { useState } from 'react';
import PageHeader from '../components/PageHeader.jsx';
import FormField from '../components/FormField.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { userService } from '../services/userService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { MESSAGES, PATTERNS } from '../utils/validators.js';
import { ROLE_LABELS } from '../utils/constants.js';
import { formatDate, initials } from '../utils/formatters.js';

export default function ProfilePage() {
  const { user, updateUser } = useAuth();
  const toast = useToast();
  const [name, setName] = useState(user.fullName);
  const [nameError, setNameError] = useState('');
  const [savingName, setSavingName] = useState(false);
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [pwErrors, setPwErrors] = useState({});
  const [savingPw, setSavingPw] = useState(false);

  const saveName = async (e) => {
    e.preventDefault();
    if (!name.trim()) return setNameError(MESSAGES.required);
    if (!PATTERNS.personName.test(name.trim())) return setNameError(MESSAGES.personName);
    setSavingName(true);
    try {
      const updated = await userService.updateProfile({ fullName: name.trim() });
      updateUser(updated);
      toast.success('Profile updated.');
    } catch (err) {
      setNameError(getFieldErrors(err).fullName || '');
      toast.error(getErrorMessage(err));
    } finally {
      setSavingName(false);
    }
  };

  const changePw = (e) => {
    const { name: field, value } = e.target;
    setPw((v) => ({ ...v, [field]: value }));
    setPwErrors((er) => ({ ...er, [field]: undefined }));
  };

  const savePassword = async (e) => {
    e.preventDefault();
    const errors = {};
    if (!pw.currentPassword) errors.currentPassword = MESSAGES.required;
    if (!pw.newPassword) errors.newPassword = MESSAGES.required;
    else if (!PATTERNS.password.test(pw.newPassword)) errors.newPassword = MESSAGES.password;
    if (pw.confirmPassword !== pw.newPassword) errors.confirmPassword = 'Passwords do not match';
    setPwErrors(errors);
    if (Object.keys(errors).length) return;

    setSavingPw(true);
    try {
      await userService.changePassword({ currentPassword: pw.currentPassword, newPassword: pw.newPassword });
      toast.success('Password changed. Use the new password next time you log in.');
      setPw({ currentPassword: '', newPassword: '', confirmPassword: '' });
    } catch (err) {
      setPwErrors(getFieldErrors(err));
      toast.error(getErrorMessage(err));
    } finally {
      setSavingPw(false);
    }
  };

  return (
    <>
      <PageHeader title="My profile" subtitle="Your account details and password" />
      <div className="details-grid">
        <section className="card profile-card">
          <div className="profile-head">
            <span className="avatar avatar-lg">{initials(user.fullName)}</span>
            <div>
              <h2>{user.fullName}</h2>
              <StatusBadge status="ACTIVE" label={ROLE_LABELS[user.role]} />
            </div>
          </div>
          <dl className="info-list">
            <div><dt>Email</dt><dd>{user.email}</dd></div>
            <div><dt>Role</dt><dd>{ROLE_LABELS[user.role]}</dd></div>
            {user.role === 'DOCTOR' && <div><dt>Doctor profile</dt><dd>{user.doctorName || 'Not linked'}</dd></div>}
            <div><dt>Member since</dt><dd>{formatDate(user.createdAt?.slice(0, 10))}</dd></div>
          </dl>
          <form onSubmit={saveName} noValidate className="stack-form">
            <FormField label="Display name" name="fullName" required value={name} error={nameError} onChange={(e) => { setName(e.target.value); setNameError(''); }} />
            <button type="submit" className="btn btn-primary" disabled={savingName || name.trim() === user.fullName}>
              {savingName ? 'Saving...' : 'Save name'}
            </button>
          </form>
        </section>

        <section className="card">
          <div className="card-header"><h2>Change password</h2></div>
          <form onSubmit={savePassword} noValidate className="stack-form">
            <FormField label="Current password" name="currentPassword" type="password" autoComplete="current-password" required value={pw.currentPassword} error={pwErrors.currentPassword} onChange={changePw} />
            <FormField label="New password" name="newPassword" type="password" autoComplete="new-password" required value={pw.newPassword} error={pwErrors.newPassword} onChange={changePw} hint="8+ characters with letters and numbers" />
            <FormField label="Confirm new password" name="confirmPassword" type="password" autoComplete="new-password" required value={pw.confirmPassword} error={pwErrors.confirmPassword} onChange={changePw} />
            <button type="submit" className="btn btn-primary" disabled={savingPw}>{savingPw ? 'Saving...' : 'Change password'}</button>
          </form>
        </section>
      </div>
    </>
  );
}
