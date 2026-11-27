import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import FormField from '../components/FormField.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import Icon from '../components/Icon.jsx';
import { patientService } from '../services/patientService.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { validatePatient } from '../utils/validators.js';
import { BLOOD_GROUPS, GENDERS } from '../utils/constants.js';
import { calculateAge, todayISO } from '../utils/formatters.js';

const EMPTY = { fullName: '', dateOfBirth: '', gender: '', phone: '', email: '', address: '', bloodGroup: '' };

/** Add Patient (/patients/new) and Edit Patient (/patients/:id/edit) share this page. */
export default function PatientFormPage() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const toast = useToast();
  const [values, setValues] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(isEdit);
  const [loadError, setLoadError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!isEdit) return;
    patientService
      .get(id)
      .then((p) =>
        setValues({
          fullName: p.fullName,
          dateOfBirth: p.dateOfBirth,
          gender: p.gender,
          phone: p.phone,
          email: p.email || '',
          address: p.address || '',
          bloodGroup: p.bloodGroup || '',
        })
      )
      .catch((err) => setLoadError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [id, isEdit]);

  const change = (e) => {
    const { name, value } = e.target;
    setValues((v) => ({ ...v, [name]: value }));
    setErrors((er) => ({ ...er, [name]: undefined }));
  };

  const submit = async (e) => {
    e.preventDefault();
    const clientErrors = validatePatient(values, todayISO());
    setErrors(clientErrors);
    if (Object.keys(clientErrors).length) {
      toast.error('Please correct the highlighted fields.');
      return;
    }
    const payload = {
      ...values,
      fullName: values.fullName.trim(),
      phone: values.phone.trim(),
      email: values.email.trim() || null,
      address: values.address.trim() || null,
      bloodGroup: values.bloodGroup || null,
    };
    setSaving(true);
    try {
      const saved = isEdit ? await patientService.update(id, payload) : await patientService.create(payload);
      toast.success(isEdit ? 'Patient details updated.' : `${saved.fullName} registered successfully.`);
      navigate(`/patients/${saved.id}`);
    } catch (err) {
      setErrors(getFieldErrors(err));
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <Spinner label="Loading patient..." />;
  if (loadError) return <ErrorState message={loadError} />;

  const age = values.dateOfBirth ? calculateAge(values.dateOfBirth) : null;

  return (
    <>
      <PageHeader
        title={isEdit ? 'Edit patient' : 'Add patient'}
        subtitle={isEdit ? values.fullName : 'Register a new patient at the clinic'}
        actions={
          <Link to={isEdit ? `/patients/${id}` : '/patients'} className="btn btn-outline">
            <Icon name="back" size={16} /> Back
          </Link>
        }
      />
      <form className="card form-card" onSubmit={submit} noValidate>
        <h2 className="form-section-title">Personal details</h2>
        <div className="form-grid">
          <FormField label="Full name" name="fullName" required value={values.fullName} error={errors.fullName} onChange={change} maxLength={100} />
          <FormField
            label="Date of birth"
            name="dateOfBirth"
            type="date"
            required
            max={todayISO()}
            value={values.dateOfBirth}
            error={errors.dateOfBirth}
            hint={age !== null && age >= 0 ? `Age: ${age} years (calculated automatically)` : undefined}
            onChange={change}
          />
          <FormField as="select" label="Gender" name="gender" required value={values.gender} error={errors.gender} onChange={change}>
            <option value="">Select gender</option>
            {GENDERS.map((g) => (
              <option key={g.value} value={g.value}>{g.label}</option>
            ))}
          </FormField>
          <FormField as="select" label="Blood group" name="bloodGroup" value={values.bloodGroup} error={errors.bloodGroup} onChange={change}>
            <option value="">Not known</option>
            {BLOOD_GROUPS.map((b) => (
              <option key={b} value={b}>{b}</option>
            ))}
          </FormField>
        </div>

        <h2 className="form-section-title">Contact</h2>
        <div className="form-grid">
          <FormField label="Phone number" name="phone" type="tel" inputMode="numeric" required maxLength={10} value={values.phone} error={errors.phone} onChange={change} hint="10-digit mobile number" />
          <FormField label="Email" name="email" type="email" value={values.email} error={errors.email} onChange={change} maxLength={120} />
        </div>
        <FormField as="textarea" rows={2} label="Address" name="address" value={values.address} error={errors.address} onChange={change} maxLength={255} />

        <div className="form-actions">
          <Link to={isEdit ? `/patients/${id}` : '/patients'} className="btn btn-outline">Cancel</Link>
          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving ? 'Saving...' : isEdit ? 'Save changes' : 'Register patient'}
          </button>
        </div>
      </form>
    </>
  );
}
