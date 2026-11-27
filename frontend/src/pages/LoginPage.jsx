import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import AuthLayout from '../layouts/AuthLayout.jsx';
import FormField from '../components/FormField.jsx';
import { useAuth } from '../hooks/useAuth.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { validateLogin } from '../utils/validators.js';

export default function LoginPage() {
  const { login, isAuthenticated, initializing } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [values, setValues] = useState({ email: '', password: '' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (!initializing && isAuthenticated) return <Navigate to="/dashboard" replace />;

  const notice = location.state?.message;

  const change = (e) => {
    const { name, value } = e.target;
    setValues((v) => ({ ...v, [name]: value }));
    setErrors((er) => ({ ...er, [name]: undefined }));
    setFormError('');
  };

  const submit = async (e) => {
    e.preventDefault();
    const clientErrors = validateLogin(values);
    setErrors(clientErrors);
    if (Object.keys(clientErrors).length) return;

    setSubmitting(true);
    try {
      await login(values.email, values.password);
      navigate(location.state?.from || '/dashboard', { replace: true });
    } catch (err) {
      setErrors(getFieldErrors(err));
      setFormError(getErrorMessage(err, 'Login failed. Please try again.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuthLayout title="Welcome back" subtitle="Log in to your CareSync account">
      {notice && !formError && <div className="alert alert-warning">{notice}</div>}
      {formError && (
        <div className="alert alert-danger" role="alert">
          {formError}
        </div>
      )}
      <form onSubmit={submit} noValidate>
        <FormField label="Email" name="email" type="email" autoComplete="username" required value={values.email} error={errors.email} onChange={change} />
        <FormField label="Password" name="password" type="password" autoComplete="current-password" required value={values.password} error={errors.password} onChange={change} />
        <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
          {submitting ? 'Logging in...' : 'Log in'}
        </button>
      </form>
      <p className="auth-switch">
        New staff member? <Link to="/register">Request an account</Link>
      </p>
      {import.meta.env.DEV && (
        <details className="demo-box">
          <summary>Demo accounts (development data)</summary>
          <ul>
            <li><strong>Admin:</strong> admin@caresync.local</li>
            <li><strong>Receptionist:</strong> reception@caresync.local</li>
            <li><strong>Doctor:</strong> arjun.mehta@caresync.local</li>
          </ul>
          <p className="text-muted">Password: the DEMO_PASSWORD value in backend/env.properties (README default: Demo@1234).</p>
        </details>
      )}
    </AuthLayout>
  );
}
