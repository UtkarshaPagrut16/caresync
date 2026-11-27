import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth.js';
import Spinner from './Spinner.jsx';
import EmptyState from './EmptyState.jsx';

/**
 * Frontend route protection:
 * - not logged in -> redirect to /login (and come back afterwards);
 * - logged in but wrong role -> "no access" message.
 * The backend enforces the same rules, so hiding a page is never the only protection.
 */
export default function ProtectedRoute({ roles, children }) {
  const { user, initializing } = useAuth();
  const location = useLocation();

  if (initializing) return <Spinner label="Restoring your session..." fullPage />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (roles && !roles.includes(user.role)) {
    return (
      <EmptyState
        icon="power"
        title="Access restricted"
        message="Your role does not have permission to open this page."
      />
    );
  }
  return children;
}
