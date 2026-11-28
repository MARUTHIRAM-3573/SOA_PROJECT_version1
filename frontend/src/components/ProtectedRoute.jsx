import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function ProtectedRoute({ children, allowedRoles = [] }) {
  const { user, isAuthenticated, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div style={{ textAlign: 'center', padding: '100px 20px', color: '#94a3b8' }}>
        Loading session...
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (allowedRoles.length > 0 && !allowedRoles.includes(user?.role)) {
    return (
      <div style={{ maxWidth: '600px', margin: '80px auto', padding: '30px', backgroundColor: '#1e293b', borderRadius: '12px', textAlign: 'center', border: '1px solid #dc2626' }}>
        <h2 style={{ color: '#ef4444', marginBottom: '12px' }}>⛔ Access Denied</h2>
        <p style={{ color: '#94a3b8', lineHeight: '1.6' }}>
          Your current account role (<strong>{user?.role}</strong>) does not have authorization to view this management portal.
        </p>
      </div>
    );
  }

  return children;
}
