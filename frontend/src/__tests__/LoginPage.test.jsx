import { describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext.jsx';
import LoginPage from '../pages/LoginPage.jsx';

function renderLogin(login) {
  return render(
    <AuthContext.Provider value={{ login, isAuthenticated: false, initializing: false }}>
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/dashboard" element={<p>Dashboard reached</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>
  );
}

describe('LoginPage', () => {
  it('shows validation messages and does not call the API for an empty form', () => {
    const login = vi.fn();
    renderLogin(login);
    fireEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(screen.getAllByText('This field is required')).toHaveLength(2);
    expect(login).not.toHaveBeenCalled();
  });

  it('logs in and navigates to the dashboard', async () => {
    const login = vi.fn().mockResolvedValue({ role: 'ADMIN' });
    renderLogin(login);
    fireEvent.change(screen.getByLabelText(/Email/), { target: { value: 'admin@caresync.local' } });
    fireEvent.change(screen.getByLabelText(/Password/), { target: { value: 'Demo@1234' } });
    fireEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(login).toHaveBeenCalledWith('admin@caresync.local', 'Demo@1234');
    await waitFor(() => expect(screen.getByText('Dashboard reached')).toBeInTheDocument());
  });

  it('shows the backend error message when login fails', async () => {
    const login = vi.fn().mockRejectedValue({ response: { status: 401, data: { message: 'Invalid email or password.' } } });
    renderLogin(login);
    fireEvent.change(screen.getByLabelText(/Email/), { target: { value: 'admin@caresync.local' } });
    fireEvent.change(screen.getByLabelText(/Password/), { target: { value: 'wrong' } });
    fireEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(await screen.findByText('Invalid email or password.')).toBeInTheDocument();
  });
});
