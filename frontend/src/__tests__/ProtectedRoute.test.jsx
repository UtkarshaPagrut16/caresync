import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext.jsx';
import ProtectedRoute from '../components/ProtectedRoute.jsx';

function renderWithAuth(authValue, roles) {
  return render(
    <AuthContext.Provider value={authValue}>
      <MemoryRouter initialEntries={['/secret']}>
        <Routes>
          <Route path="/login" element={<p>Login page</p>} />
          <Route
            path="/secret"
            element={
              <ProtectedRoute roles={roles}>
                <p>Secret content</p>
              </ProtectedRoute>
            }
          />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>
  );
}

describe('ProtectedRoute', () => {
  it('redirects anonymous users to the login page', () => {
    renderWithAuth({ user: null, initializing: false }, ['ADMIN']);
    expect(screen.getByText('Login page')).toBeInTheDocument();
  });

  it('blocks users whose role is not allowed', () => {
    renderWithAuth({ user: { role: 'RECEPTIONIST' }, initializing: false }, ['ADMIN']);
    expect(screen.getByText('Access restricted')).toBeInTheDocument();
    expect(screen.queryByText('Secret content')).not.toBeInTheDocument();
  });

  it('shows the page for allowed roles', () => {
    renderWithAuth({ user: { role: 'ADMIN' }, initializing: false }, ['ADMIN']);
    expect(screen.getByText('Secret content')).toBeInTheDocument();
  });
});
