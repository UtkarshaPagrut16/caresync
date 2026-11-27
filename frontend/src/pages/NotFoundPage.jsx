import { Link } from 'react-router-dom';
import BrandLogo from '../components/BrandLogo.jsx';

export default function NotFoundPage() {
  return (
    <main className="status-page">
      <section className="card status-card">
        <BrandLogo />
        <h1>Page not found</h1>
        <p className="text-muted">The page you are looking for does not exist or has been moved.</p>
        <Link to="/dashboard" className="btn btn-primary">Go to dashboard</Link>
      </section>
    </main>
  );
}
