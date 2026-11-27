import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import PageHeader from '../components/PageHeader.jsx';
import SearchInput from '../components/SearchInput.jsx';
import Spinner from '../components/Spinner.jsx';
import ErrorState from '../components/ErrorState.jsx';
import EmptyState from '../components/EmptyState.jsx';
import MedicalRecordModal from '../components/MedicalRecordModal.jsx';
import Icon from '../components/Icon.jsx';
import { medicalRecordService } from '../services/medicalRecordService.js';
import { useAuth } from '../hooks/useAuth.js';
import { useDebounce } from '../hooks/useDebounce.js';
import { getErrorMessage } from '../utils/errorUtils.js';
import { formatDate } from '../utils/formatters.js';

/** Admins see all records; doctors see the records they wrote and can add records for their visits. */
export default function MedicalRecordsPage() {
  const { user, hasRole } = useAuth();
  const isDoctor = hasRole('DOCTOR');
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebounce(search);
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [modal, setModal] = useState(null); // { mode, record? }

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setRecords(await medicalRecordService.list(debouncedSearch));
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch]);

  useEffect(() => {
    load();
  }, [load]);

  const canEdit = (r) => hasRole('ADMIN') || (isDoctor && r.doctorId === user.doctorId);

  return (
    <>
      <PageHeader
        title="Medical records"
        subtitle={isDoctor ? 'Records you have written for your patients' : 'All visit records in the clinic'}
        actions={
          <button type="button" className="btn btn-primary" onClick={() => setModal({ mode: 'create' })}>
            <Icon name="plus" size={16} /> New record
          </button>
        }
      />

      <div className="card">
        <div className="toolbar">
          <SearchInput value={search} onChange={setSearch} placeholder="Search patient, phone or diagnosis" label="Search medical records" />
          <span className="text-muted">{!loading && `${records.length} record(s)`}</span>
        </div>

        {error && <ErrorState message={error} onRetry={load} />}
        {loading && <Spinner label="Loading records..." />}
        {!loading && !error && records.length === 0 && (
          <EmptyState
            icon="record"
            title={search ? 'No matching records' : 'No medical records yet'}
            message="Records are written after a visit, from the Appointments page or with New record."
          />
        )}

        {!loading && records.length > 0 && (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Visit date</th>
                  <th>Patient</th>
                  {!isDoctor && <th>Doctor</th>}
                  <th>Diagnosis</th>
                  <th className="actions-col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {records.map((r) => (
                  <tr key={r.id}>
                    <td>{formatDate(r.visitDate)}</td>
                    <td><Link to={`/patients/${r.patientId}`} className="link">{r.patientName}</Link></td>
                    {!isDoctor && <td>{r.doctorName}<small className="cell-sub">{r.specialization}</small></td>}
                    <td className="truncate">{r.diagnosis}</td>
                    <td className="actions-col">
                      <div className="row-actions">
                        <button type="button" className="icon-btn" title="View" aria-label={`View record of ${r.patientName}`} onClick={() => setModal({ mode: 'view', record: r })}>
                          <Icon name="eye" size={16} />
                        </button>
                        {canEdit(r) && (
                          <button type="button" className="icon-btn" title="Edit" aria-label={`Edit record of ${r.patientName}`} onClick={() => setModal({ mode: 'edit', record: r })}>
                            <Icon name="edit" size={16} />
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

      {modal && (
        <MedicalRecordModal
          mode={modal.mode}
          record={modal.record}
          canEdit={modal.record ? canEdit(modal.record) : false}
          onClose={() => setModal(null)}
          onSaved={() => {
            setModal(null);
            load();
          }}
        />
      )}
    </>
  );
}
