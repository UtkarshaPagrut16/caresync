import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import BrandLogo from '../components/BrandLogo.jsx';
import Spinner from '../components/Spinner.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { fetchHealth } from '../services/healthService.js';
import { getErrorMessage } from '../utils/errorUtils.js';
import { formatDateTime } from '../utils/formatters.js';

/**
 * Phase 1 integration check: React -> Axios -> Spring Boot -> MySQL.
 * Shows whether the API is reachable and whether it can talk to the database.
 */
export default function SystemStatusPage() {
  const [health, setHealth] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const loadHealth = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const result = await fetchHealth();
      setHealth(result);
    } catch (err) {
      setHealth(null);
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadHealth();
  }, [loadHealth]);

  const data = health?.data;

  return (
    <main className="status-page">
      <section className="card status-card">
        <BrandLogo />
        <h1>System status</h1>
        <p className="text-muted">
          Confirms that the React frontend can reach the Spring Boot API, and that the API can reach MySQL.
        </p>

        {loading && <Spinner label="Checking backend..." />}

        {!loading && error && (
          <div className="alert alert-danger" role="alert">
            <strong>Backend unreachable.</strong> {error}
          </div>
        )}

        {!loading && data && (
          <>
            <div className={`alert ${health.success ? 'alert-success' : 'alert-warning'}`} role="status">
              {health.message}
            </div>
            <dl className="status-grid">
              <div>
                <dt>API server</dt>
                <dd><StatusBadge status={data.apiStatus} /></dd>
              </div>
              <div>
                <dt>Database</dt>
                <dd><StatusBadge status={data.databaseStatus} /></dd>
              </div>
              <div>
                <dt>Database engine</dt>
                <dd>{data.databaseProduct || '—'}</dd>
              </div>
              <div>
                <dt>Server time</dt>
                <dd>{formatDateTime(data.serverTime)}</dd>
              </div>
            </dl>
          </>
        )}

        <div className="form-actions">
          <Link to="/login" className="btn btn-outline">Go to login</Link>
          <button type="button" className="btn btn-primary" onClick={loadHealth} disabled={loading}>
            {loading ? 'Checking...' : 'Check again'}
          </button>
        </div>
      </section>
    </main>
  );
}
