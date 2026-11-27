import BrandLogo from '../components/BrandLogo.jsx';

/** Two-column layout for Login and Registration. */
export default function AuthLayout({ title, subtitle, children }) {
  return (
    <main className="auth-page">
      <section className="auth-hero" aria-hidden="true">
        <BrandLogo />
        <h2>Clinic management, in sync.</h2>
        <p>Patients, doctors, schedules, appointments and medical records — one place for the whole clinic team.</p>
        <ul>
          <li>Conflict-free appointment booking</li>
          <li>Doctor availability and time slots</li>
          <li>Complete patient medical history</li>
          <li>Role-based access for every staff member</li>
        </ul>
      </section>
      <section className="auth-panel">
        <div className="auth-card card">
          <div className="auth-mobile-brand">
            <BrandLogo />
          </div>
          <h1>{title}</h1>
          {subtitle && <p className="text-muted">{subtitle}</p>}
          {children}
        </div>
      </section>
    </main>
  );
}
