import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import BrandLogo from '../components/BrandLogo.jsx';
import Icon from '../components/Icon.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import { useAuth } from '../hooks/useAuth.js';
import { ROLE_LABELS } from '../utils/constants.js';
import { initials } from '../utils/formatters.js';

/** Sidebar items and which roles can see them (the backend enforces the same rules). */
const NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: 'dashboard', roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR'] },
  { to: '/patients', label: 'Patients', icon: 'patients', roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR'] },
  { to: '/doctors', label: 'Doctors', icon: 'doctor', roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR'] },
  { to: '/appointments', label: 'Appointments', icon: 'calendar', roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR'] },
  { to: '/availability', label: 'Doctor Availability', icon: 'clock', roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR'] },
  { to: '/medical-records', label: 'Medical Records', icon: 'record', roles: ['ADMIN', 'DOCTOR'] },
  { to: '/users', label: 'User Management', icon: 'users', roles: ['ADMIN'] },
  { to: '/profile', label: 'My Profile', icon: 'user', roles: ['ADMIN', 'RECEPTIONIST', 'DOCTOR'] },
];

export default function AppLayout() {
  const { user, logout } = useAuth();
  const location = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);
  const [confirmLogout, setConfirmLogout] = useState(false);

  // Close the mobile menu after navigating.
  useEffect(() => setMenuOpen(false), [location.pathname]);

  const items = NAV_ITEMS.filter((item) => item.roles.includes(user.role));

  return (
    <div className={`app-shell ${menuOpen ? 'menu-open' : ''}`}>
      <aside className="sidebar" aria-label="Main navigation">
        <BrandLogo />
        <nav>
          {items.map((item) => (
            <NavLink key={item.to} to={item.to} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <Icon name={item.icon} />
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>
        <button type="button" className="nav-link logout-link" onClick={() => setConfirmLogout(true)}>
          <Icon name="logout" />
          <span>Log out</span>
        </button>
      </aside>
      {menuOpen && <div className="sidebar-overlay" onClick={() => setMenuOpen(false)} />}

      <div className="main-area">
        <header className="topbar">
          <button type="button" className="icon-btn menu-btn" aria-label="Open menu" onClick={() => setMenuOpen(true)}>
            <Icon name="menu" />
          </button>
          <div className="topbar-spacer" />
          <NavLink to="/profile" className="user-chip">
            <span className="avatar">{initials(user.fullName)}</span>
            <span className="user-chip-text">
              <strong>{user.fullName}</strong>
              <small>{ROLE_LABELS[user.role]}</small>
            </span>
          </NavLink>
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>

      {confirmLogout && (
        <ConfirmDialog
          title="Log out"
          message="Do you want to log out of CareSync?"
          confirmLabel="Log out"
          tone="primary"
          onConfirm={logout}
          onCancel={() => setConfirmLogout(false)}
        />
      )}
    </div>
  );
}
