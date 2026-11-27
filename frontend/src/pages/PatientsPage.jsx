import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import SearchInput from '../components/SearchInput.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import Icon from '../components/Icon.jsx';
import { patientService } from '../services/patientService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useToast } from '../hooks/useToast.js';
import { useDebounce } from '../hooks/useDebounce.js';
import { getErrorMessage } from '../utils/errorUtils.js';
import { formatDate, titleCase } from '../utils/formatters.js';

export default function PatientsPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search);
  const [patients, setPatients] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [toDelete, setToDelete] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const canEdit = hasRole('ADMIN', 'RECEPTIONIST');
  const canDelete = hasRole('ADMIN');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setPatients(await patientService.list(debouncedSearch));
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch]);

  useEffect(() => {
    load();
  }, [load]);

  const confirmDelete = async () => {
    setDeleting(true);
    try {
      await patientService.remove(toDelete.id);
      toast.success(`${toDelete.fullName} was deleted.`);
      setToDelete(null);
      load();
    } catch (err) {
      toast.error(getErrorMessage(err));
      setToDelete(null);
    } finally {
      setDeleting(false);
    }
  };

  return (
    <>
      <PageHeader
        title="Patients"
        subtitle={hasRole('DOCTOR') ? 'Patients who have appointments with you' : 'All registered patients'}
        actions={
          canEdit && (
            <Link to="/patients/new" className="btn btn-primary">
              <Icon name="plus" size={16} /> Add patient
            </Link>
          )
        }
      />

      <div className="card">
        <div className="toolbar">
          <SearchInput value={search} onChange={setSearch} placeholder="Search by name or phone number" label="Search patients" />
          <span className="text-muted">{!loading && `${patients.length} patient(s)`}</span>
        </div>

        {error && <ErrorState message={error} onRetry={load} />}
        {loading && <Spinner label="Loading patients..." />}
        {!loading && !error && patients.length === 0 && (
          <EmptyState
            icon="patients"
            title={search ? 'No matching patients' : 'No patients yet'}
            message={search ? 'Try a different name or phone number.' : 'Registered patients will appear here.'}
            action={canEdit && !search && <Link to="/patients/new" className="btn btn-primary">Register first patient</Link>}
          />
        )}

        {!loading && patients.length > 0 && (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Patient</th>
                  <th>Age / Gender</th>
                  <th>Phone</th>
                  <th>Blood group</th>
                  <th>Registered</th>
                  <th className="actions-col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {patients.map((p) => (
                  <tr key={p.id}>
                    <td>
                      <Link to={`/patients/${p.id}`} className="link"><strong>{p.fullName}</strong></Link>
                      <small className="cell-sub">ID #{p.id}{p.email ? ` · ${p.email}` : ''}</small>
                    </td>
                    <td>{p.age} yrs · {titleCase(p.gender)}</td>
                    <td>{p.phone}</td>
                    <td>{p.bloodGroup || '—'}</td>
                    <td>{formatDate(p.registrationDate)}</td>
                    <td className="actions-col">
                      <div className="row-actions">
                        <Link to={`/patients/${p.id}`} className="icon-btn" title="View details" aria-label={`View ${p.fullName}`}>
                          <Icon name="eye" size={16} />
                        </Link>
                        {canEdit && (
                          <>
                            <Link to={`/appointments/book?patientId=${p.id}`} className="icon-btn" title="Book appointment" aria-label={`Book appointment for ${p.fullName}`}>
                              <Icon name="calendar" size={16} />
                            </Link>
                            <Link to={`/patients/${p.id}/edit`} className="icon-btn" title="Edit" aria-label={`Edit ${p.fullName}`}>
                              <Icon name="edit" size={16} />
                            </Link>
                          </>
                        )}
                        {canDelete && (
                          <button type="button" className="icon-btn icon-danger" title="Delete" aria-label={`Delete ${p.fullName}`} onClick={() => setToDelete(p)}>
                            <Icon name="trash" size={16} />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {toDelete && (
        <ConfirmDialog
          title="Delete patient"
          message={`Delete ${toDelete.fullName}? Patients with appointments or medical records cannot be deleted, to protect their history.`}
          confirmLabel="Delete patient"
          busy={deleting}
          onConfirm={confirmDelete}
          onCancel={() => setToDelete(null)}
        />
      )}
    </>
  );
}
