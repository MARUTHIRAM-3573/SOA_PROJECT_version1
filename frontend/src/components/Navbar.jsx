import React from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function Navbar() {
  const { user, isAuthenticated, isStaff, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const isActive = (path) => location.pathname === path;

  return (
    <nav style={{
      backgroundColor: '#0f172a',
      borderBottom: '1px solid #1e293b',
      padding: '0.9rem 2rem',
      position: 'sticky',
      top: 0,
      zIndex: 100,
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      boxShadow: '0 4px 12px rgba(0,0,0,0.3)'
    }}>
      {/* Brand */}
      <Link to="/" style={{ textDecoration: 'none', display: 'flex', alignItems: 'center', gap: '10px' }}>
        <span style={{ fontSize: '1.6rem' }}>✨</span>
        <div>
          <span style={{ color: '#f8fafc', fontWeight: 800, fontSize: '1.25rem', letterSpacing: '-0.5px' }}>
            STARLIGHT
          </span>
          <span style={{ color: '#38bdf8', fontWeight: 400, fontSize: '1.25rem', marginLeft: '6px' }}>
            STAYS
          </span>
          <span style={{ display: 'block', fontSize: '0.65rem', color: '#94a3b8', letterSpacing: '1px', textTransform: 'uppercase' }}>
            Resorts &amp; Hospitality
          </span>
        </div>
      </Link>

      {/* Navigation Links */}
      <div style={{ display: 'flex', alignItems: 'center', gap: '20px' }}>
        <Link to="/" style={{
          color: isActive('/') ? '#38bdf8' : '#cbd5e1',
          textDecoration: 'none',
          fontWeight: 500,
          fontSize: '0.95rem',
        }}>Home</Link>

        <Link to="/properties" style={{
          color: isActive('/properties') ? '#38bdf8' : '#cbd5e1',
          textDecoration: 'none',
          fontWeight: 500,
          fontSize: '0.95rem',
        }}>Resorts</Link>

        <Link to="/rooms" style={{
          color: isActive('/rooms') ? '#38bdf8' : '#cbd5e1',
          textDecoration: 'none',
          fontWeight: 500,
          fontSize: '0.95rem',
        }}>Room Catalog</Link>

        <Link to="/availability" style={{
          color: isActive('/availability') ? '#38bdf8' : '#f59e0b',
          textDecoration: 'none',
          fontWeight: 600,
          fontSize: '0.95rem',
          display: 'flex',
          alignItems: 'center',
          gap: '4px'
        }}>
          <span>📅 Check Availability</span>
        </Link>

        {isAuthenticated && (
          <Link to="/my-bookings" style={{
            color: isActive('/my-bookings') ? '#38bdf8' : '#cbd5e1',
            textDecoration: 'none',
            fontWeight: 500,
            fontSize: '0.95rem',
          }}>My Bookings</Link>
        )}

        {isStaff && (
          <div style={{ display: 'flex', gap: '14px', marginLeft: '8px', paddingLeft: '14px', borderLeft: '1px solid #334155' }}>
            <Link to="/admin" style={{
              color: isActive('/admin') || isActive('/admin/dashboard') ? '#38bdf8' : '#a855f7',
              textDecoration: 'none',
              fontWeight: 600,
              fontSize: '0.9rem',
            }}>📊 Dashboard</Link>

            <Link to="/admin/properties" style={{
              color: isActive('/admin/properties') ? '#38bdf8' : '#c084fc',
              textDecoration: 'none',
              fontWeight: 500,
              fontSize: '0.9rem',
            }}>⚙️ Properties</Link>

            <Link to="/admin/rooms" style={{
              color: isActive('/admin/rooms') ? '#38bdf8' : '#c084fc',
              textDecoration: 'none',
              fontWeight: 500,
              fontSize: '0.9rem',
            }}>🛏️ Rooms</Link>

            <Link to="/admin/bookings" style={{
              color: isActive('/admin/bookings') ? '#38bdf8' : '#c084fc',
              textDecoration: 'none',
              fontWeight: 500,
              fontSize: '0.9rem',
            }}>📋 All Reservations</Link>
          </div>
        )}
      </div>

      {/* User / Auth State */}
      <div style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
        {isAuthenticated ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
            <div style={{ textAlign: 'right' }}>
              <div style={{ color: '#f8fafc', fontSize: '0.9rem', fontWeight: 600 }}>{user?.fullName || user?.username}</div>
              <span style={{
                fontSize: '0.7rem',
                padding: '2px 8px',
                borderRadius: '999px',
                backgroundColor: user?.role === 'ADMIN' ? '#7e22ce' : user?.role === 'STAFF' ? '#1d4ed8' : '#047857',
                color: '#fff',
                fontWeight: 700
              }}>
                {user?.role}
              </span>
            </div>
            <button
              onClick={handleLogout}
              style={{
                backgroundColor: '#334155',
                color: '#f8fafc',
                border: 'none',
                padding: '7px 14px',
                borderRadius: '6px',
                cursor: 'pointer',
                fontSize: '0.85rem',
                fontWeight: 600
              }}
            >
              Logout
            </button>
          </div>
        ) : (
          <div style={{ display: 'flex', gap: '10px' }}>
            <Link to="/login" style={{
              color: '#f8fafc',
              textDecoration: 'none',
              padding: '7px 14px',
              borderRadius: '6px',
              border: '1px solid #475569',
              fontSize: '0.9rem',
              fontWeight: 500
            }}>Login</Link>

            <Link to="/register" style={{
              backgroundColor: '#2563eb',
              color: '#fff',
              textDecoration: 'none',
              padding: '7px 16px',
              borderRadius: '6px',
              fontSize: '0.9rem',
              fontWeight: 600
            }}>Register</Link>
          </div>
        )}
      </div>
    </nav>
  );
}
