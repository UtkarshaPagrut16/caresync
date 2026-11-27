import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import FormField from '../components/FormField.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import Icon from '../components/Icon.jsx';
import { doctorService } from '../services/doctorService.js';
import { useToast } from '../hooks/useToast.js';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';
import { validateDoctor } from '../utils/validators.js';

const EMPTY = {
  fullName: '',
  specialization: '',
  qualification: '',
  phone: '',
  email: '',
  consultationFee: '',
  experienceYears: '',
  active: true,
};

/** Add Doctor (/doctors/new) and Edit Doctor (/doctors/:id/edit). */
export default function DoctorFormPage() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const toast = useToast();
  const [values, setValues] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [specializations, setSpecializations] = useState([]);
  const [loading, setLoading] = useState(isEdit);
  const [loadError, setLoadError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    doctorService.specializations().then(setSpecializations).catch(() => setSpecializations([]));
    if (!isEdit) return;
    doctorService
      .get(id)
      .then((d) =>
        setValues({
          fullName: d.fullName,
          specialization: d.specialization,
          qualification: d.qualification,
          phone: d.phone,
          email: d.email,
          consultationFee: String(d.consultationFee),
          experienceYears: String(d.experienceYears),
          active: d.active,
        })
      )
      .catch((err) => setLoadError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [id, isEdit]);

  const change = (e) => {
    const { name, value, type, checked } = e.target;
    setValues((v) => ({ ...v, [name]: type === 'checkbox' ? checked : value }));
    setErrors((er) => ({ ...er, [name]: undefined }));
  };

  const submit = async (e) => {
    e.preventDefault();
    const clientErrors = validateDoctor(values);
    setErrors(clientErrors);
    if (Object.keys(clientErrors).length) {
      toast.error('Please correct the highlighted fields.');
      return;
    }
    const payload = {
      fullName: values.fullName.trim(),
      specialization: values.specialization.trim(),
      qualification: values.qualification.trim(),
      phone: values.phone.trim(),
      email: values.email.trim(),
      consultationFee: Number(values.consultationFee),
      experienceYears: Number(values.experienceYears),
      active: values.active,
    };
    setSaving(true);
    try {
      const saved = isEdit ? await doctorService.update(id, payload) : await doctorService.create(payload);
      if (isEdit) {
        toast.success('Doctor details updated.');
        navigate(`/doctors/${saved.id}`);
      } else {
        toast.success(`${saved.fullName} added. Now set the working schedule.`);
        navigate(`/availability?doctorId=${saved.id}`);
      }
    } catch (err) {
      setErrors(getFieldErrors(err));
      toast.error(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <Spinner label="Loading doctor..." />;
  if (loadError) return <ErrorState message={loadError} />;

  return (
    <>
      <PageHeader
        title={isEdit ? 'Edit doctor' : 'Add doctor'}
        subtitle={isEdit ? values.fullName : 'Create a doctor profile; set the schedule next'}
        actions={<Link to={isEdit ? `/doctors/${id}` : '/doctors'} className="btn btn-outline"><Icon name="back" size={16} /> Back</Link>}
      />
      <form className="card form-card" onSubmit={submit} noValidate>
        <h2 className="form-section-title">Professional details</h2>
        <div className="form-grid">
          <FormField label="Full name" name="fullName" required placeholder="Dr. Firstname Lastname" value={values.fullName} error={errors.fullName} onChange={change} maxLength={100} />
          <FormField label="Specialization" name="specialization" required list="specialization-options" value={values.specialization} error={errors.specialization} onChange={change} maxLength={60} hint="Choose an existing one or type a new specialization" />
          <datalist id="specialization-options">
            {specializations.map((s) => (
              <option key={s} value={s} />
            ))}
          </datalist>
          <FormField label="Qualification" name="qualification" required placeholder="MBBS, MD" value={values.qualification} error={errors.qualification} onChange={change} maxLength={120} />
          <FormField label="Experience (years)" name="experienceYears" type="number" min="0" max="60" step="1" required value={values.experienceYears} error={errors.experienceYears} onChange={change} />
          <FormField label="Consultation fee (₹)" name="consultationFee" type="number" min="0" step="0.01" required value={values.consultationFee} error={errors.consultationFee} onChange={change} />
        </div>

        <h2 className="form-section-title">Contact</h2>
        <div className="form-grid">
          <FormField label="Phone number" name="phone" type="tel" inputMode="numeric" maxLength={10} required value={values.phone} error={errors.phone} onChange={change} />
          <FormField label="Email" name="email" type="email" required value={values.email} error={errors.email} onChange={change} maxLength={120} />
        </div>

        <label className="checkbox">
          <input type="checkbox" name="active" checked={values.active} onChange={change} />
          <span>Active — available for new appointments</span>
        </label>

        <div className="form-actions">
          <Link to={isEdit ? `/doctors/${id}` : '/doctors'} className="btn btn-outline">Cancel</Link>
          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving ? 'Saving...' : isEdit ? 'Save changes' : 'Add doctor'}
          </button>
        </div>
      </form>
    </>
  );
}
