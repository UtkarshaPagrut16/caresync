import { useState } from 'react';
import { Link } from 'react-router-dom';
import AuthLayout from '../layouts/AuthLayout.jsx';
import FormField from '../components/FormField.jsx';
import { authService } from '../services/authService.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { validateRegistration } from '../utils/validators.js';

const INITIAL = { fullName: '', email: '', password: '', confirmPassword: '', role: 'RECEPTIONIST' };

/** Staff self-registration. The account stays inactive until an administrator approves it. */
export default function RegisterPage() {
  const [values, setValues] = useState(INITIAL);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [registered, setRegistered] = useState(null);

  const change = (e) => {
    const { name, value } = e.target;
    setValues((v) => ({ ...v, [name]: value }));
    setErrors((er) => ({ ...er, [name]: undefined }));
    setFormError('');
  };

  const submit = async (e) => {
    e.preventDefault();
    const clientErrors = validateRegistration(values);
    setErrors(clientErrors);
    if (Object.keys(clientErrors).length) return;

    setSubmitting(true);
    try {
      const { confirmPassword, ...payload } = values;
      const user = await authService.register({ ...payload, fullName: payload.fullName.trim(), email: payload.email.trim() });
      setRegistered(user);
    } catch (err) {
      setErrors(getFieldErrors(err));
      setFormError(getErrorMessage(err, 'Registration failed. Please try again.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (registered) {
    return (
      <AuthLayout title="Registration received">
        <div className="alert alert-success">
          Thank you, {registered.fullName}. Your account <strong>{registered.email}</strong> has been created and is
          waiting for administrator approval.
        </div>
        <p className="text-muted">
          You can log in as soon as an administrator activates your account in User Management.
          {registered.role === 'DOCTOR' && ' The administrator will also link it to your doctor profile.'}
        </p>
        <Link to="/login" className="btn btn-primary btn-block">
          Back to login
        </Link>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout title="Request an account" subtitle="Accounts are activated by the clinic administrator">
      {formError && (
        <div className="alert alert-danger" role="alert">
          {formError}
        </div>
      )}
      <form onSubmit={submit} noValidate>
        <FormField label="Full name" name="fullName" required autoComplete="name" value={values.fullName} error={errors.fullName} onChange={change} />
        <FormField label="Email" name="email" type="email" required autoComplete="email" value={values.email} error={errors.email} onChange={change} />
        <FormField as="select" label="I am a" name="role" required value={values.role} error={errors.role} onChange={change}>
          <option value="RECEPTIONIST">Receptionist</option>
          <option value="DOCTOR">Doctor</option>
        </FormField>
        <div className="form-grid">
          <FormField label="Password" name="password" type="password" required autoComplete="new-password" value={values.password} error={errors.password} onChange={change} hint="8+ characters, letters and numbers" />
          <FormField label="Confirm password" name="confirmPassword" type="password" required autoComplete="new-password" value={values.confirmPassword} error={errors.confirmPassword} onChange={change} />
        </div>
        <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
          {submitting ? 'Submitting...' : 'Create account'}
        </button>
      </form>
      <p className="auth-switch">
        Already have an account? <Link to="/login">Log in</Link>
      </p>
    </AuthLayout>
  );
}
