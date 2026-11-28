import React from 'react';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import { render, screen, act } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider, useAuth } from '../context/AuthContext';
import { ProtectedRoute } from '../components/ProtectedRoute';

function TestConsumer() {
  const { user, isAuthenticated, isAdmin, isStaff, isGuest, login, logout } = useAuth();
  return (
    <div>
      <div data-testid="auth-status">{isAuthenticated ? 'LOGGED_IN' : 'LOGGED_OUT'}</div>
      <div data-testid="user-role">{user?.role || 'NONE'}</div>
      <div data-testid="is-admin">{isAdmin ? 'YES' : 'NO'}</div>
      <div data-testid="is-staff">{isStaff ? 'YES' : 'NO'}</div>
      <div data-testid="is-guest">{isGuest ? 'YES' : 'NO'}</div>
      <button onClick={() => logout()} data-testid="logout-btn">Logout</button>
    </div>
  );
}

describe('Frontend Authentication and Session Management', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('initializes with logged-out state when localStorage is empty', () => {
    render(
      <AuthProvider>
        <TestConsumer />
      </AuthProvider>
    );

    expect(screen.getByTestId('auth-status')).toHaveTextContent('LOGGED_OUT');
    expect(screen.getByTestId('user-role')).toHaveTextContent('NONE');
    expect(screen.getByTestId('is-admin')).toHaveTextContent('NO');
  });

  it('restores user session from localStorage tokens correctly', () => {
    const mockUser = { id: 1, username: 'adminuser', role: 'ADMIN' };
    localStorage.setItem('starlight_jwt_token', 'mock.jwt.token');
    localStorage.setItem('starlight_user', JSON.stringify(mockUser));

    render(
      <AuthProvider>
        <TestConsumer />
      </AuthProvider>
    );

    expect(screen.getByTestId('auth-status')).toHaveTextContent('LOGGED_IN');
    expect(screen.getByTestId('user-role')).toHaveTextContent('ADMIN');
    expect(screen.getByTestId('is-admin')).toHaveTextContent('YES');
    expect(screen.getByTestId('is-staff')).toHaveTextContent('YES');
    expect(screen.getByTestId('is-guest')).toHaveTextContent('NO');
  });

  it('clears localStorage session on logout', () => {
    const mockUser = { id: 2, username: 'guestuser', role: 'GUEST' };
    localStorage.setItem('starlight_jwt_token', 'mock.jwt.token');
    localStorage.setItem('starlight_user', JSON.stringify(mockUser));

    render(
      <AuthProvider>
        <TestConsumer />
      </AuthProvider>
    );

    expect(screen.getByTestId('auth-status')).toHaveTextContent('LOGGED_IN');

    act(() => {
      screen.getByTestId('logout-btn').click();
    });

    expect(screen.getByTestId('auth-status')).toHaveTextContent('LOGGED_OUT');
    expect(localStorage.getItem('starlight_jwt_token')).toBeNull();
    expect(localStorage.getItem('starlight_user')).toBeNull();
  });
});

describe('ProtectedRoute Access Control', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('redirects unauthenticated users to /login', () => {
    render(
      <MemoryRouter initialEntries={['/protected']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<div>LOGIN_PAGE</div>} />
            <Route
              path="/protected"
              element={
                <ProtectedRoute>
                  <div>PROTECTED_CONTENT</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('LOGIN_PAGE')).toBeInTheDocument();
    expect(screen.queryByText('PROTECTED_CONTENT')).not.toBeInTheDocument();
  });

  it('displays Access Denied when user does not have allowed role', () => {
    const guestUser = { id: 3, username: 'guest', role: 'GUEST' };
    localStorage.setItem('starlight_jwt_token', 'mock.jwt.token');
    localStorage.setItem('starlight_user', JSON.stringify(guestUser));

    render(
      <MemoryRouter initialEntries={['/admin/properties']}>
        <AuthProvider>
          <Routes>
            <Route
              path="/admin/properties"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <div>ADMIN_PROPERTIES_PAGE</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText(/Access Denied/i)).toBeInTheDocument();
    expect(screen.getByText(/GUEST/)).toBeInTheDocument();
    expect(screen.queryByText('ADMIN_PROPERTIES_PAGE')).not.toBeInTheDocument();
  });

  it('renders protected component when user possesses required role', () => {
    const adminUser = { id: 1, username: 'admin', role: 'ADMIN' };
    localStorage.setItem('starlight_jwt_token', 'mock.jwt.token');
    localStorage.setItem('starlight_user', JSON.stringify(adminUser));

    render(
      <MemoryRouter initialEntries={['/admin/properties']}>
        <AuthProvider>
          <Routes>
            <Route
              path="/admin/properties"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <div>ADMIN_PROPERTIES_PAGE</div>
                </ProtectedRoute>
              }
            />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('ADMIN_PROPERTIES_PAGE')).toBeInTheDocument();
  });
});
