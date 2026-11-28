import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { api } from '../services/api';
import { AlertBanner } from '../components/AlertBanner';
import { Link } from 'react-router-dom';

export function AdminDashboardPage() {
  const { user, isAdmin, isStaff } = useAuth();

  const [activeTab, setActiveTab] = useState(isAdmin ? 'users' : 'bookings');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState(null);

  // Data states
  const [users, setUsers] = useState([]);
  const [properties, setProperties] = useState([]);
  const [rooms, setRooms] = useState([]);
  const [roomTypes, setRoomTypes] = useState([]);
  const [bookings, setBookings] = useState([]);

  // Inspection state
  const [inspectPropertyId, setInspectPropertyId] = useState('');
  const [inspectCheckIn, setInspectCheckIn] = useState('');
  const [inspectCheckOut, setInspectCheckOut] = useState('');
  const [availableRooms, setAvailableRooms] = useState(null);
  const [inspecting, setInspecting] = useState(false);

  // Status updating state
  const [updatingRoomId, setUpdatingRoomId] = useState(null);

  useEffect(() => {
    loadDashboardData();
  }, []);

  const loadDashboardData = async () => {
    setLoading(true);
    setError(null);
    try {
      const promises = [
        api.properties.getAll(),
        api.rooms.getAll(),
        api.roomTypes.getAll(),
        api.bookings.getAll(),
      ];

      // Only Admin can call getAllUsers
      if (isAdmin) {
        promises.push(api.auth.getAllUsers().catch(() => []));
      }

      const results = await Promise.all(promises);
      setProperties(results[0] || []);
      setRooms(results[1] || []);
      setRoomTypes(results[2] || []);
      setBookings(results[3] || []);

      if (isAdmin && results[4]) {
        setUsers(results[4]);
      }

      if (results[0] && results[0].length > 0) {
        setInspectPropertyId(results[0][0].id);
      }
    } catch (err) {
      setError(err.message || 'Failed to load administrative overview');
    } finally {
      setLoading(false);
    }
  };

  const handleToggleRoomStatus = async (roomId, currentStatus) => {
    setUpdatingRoomId(roomId);
    setError(null);
    setSuccess(null);

    const newStatus = currentStatus === 'ACTIVE' ? 'MAINTENANCE' : 'ACTIVE';
    try {
      await api.rooms.updateStatus(roomId, newStatus);
      setSuccess(`Room #${roomId} status successfully updated to ${newStatus}.`);
      setRooms((prev) =>
        prev.map((r) => (r.id === roomId ? { ...r, status: newStatus } : r))
      );
    } catch (err) {
      setError(err.message || 'Failed to update operational room status');
    } finally {
      setUpdatingRoomId(null);
    }
  };

  const handleCheckAvailability = async (e) => {
    e.preventDefault();
    if (!inspectPropertyId || !inspectCheckIn || !inspectCheckOut) {
      setError('Please select property, check-in, and check-out dates.');
      return;
    }
    setInspecting(true);
    setError(null);
    try {
      const data = await api.availability.check(inspectPropertyId, inspectCheckIn, inspectCheckOut);
      setAvailableRooms(data);
    } catch (err) {
      setError(err.message || 'Failed to calculate room availability');
      setAvailableRooms(null);
    } finally {
      setInspecting(false);
    }
  };

  // KPI Calculations
  const totalActiveRooms = rooms.filter((r) => r.status === 'ACTIVE').length;
  const totalMaintenanceRooms = rooms.filter((r) => r.status === 'MAINTENANCE').length;
  const totalConfirmedBookings = bookings.filter((b) => b.status === 'CONFIRMED').length;
  const totalCancelledBookings = bookings.filter((b) => b.status === 'CANCELLED').length;

  return (
    <div style={{ maxWidth: '1280px', margin: '0 auto', padding: '40px 20px' }}>
      {/* Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '16px', marginBottom: '28px' }}>
        <div>
          <span style={{
            fontSize: '0.8rem',
            padding: '3px 10px',
            borderRadius: '999px',
            backgroundColor: isAdmin ? '#7e22ce' : '#1d4ed8',
            color: '#fff',
            fontWeight: 700,
            letterSpacing: '1px',
            textTransform: 'uppercase'
          }}>
            {isAdmin ? 'System Administrator Portal' : 'Staff Operations Portal'}
          </span>
          <h1 style={{ fontSize: '2.4rem', color: '#f8fafc', fontWeight: 800, marginTop: '8px' }}>
            Operations &amp; Governance Center
          </h1>
          <p style={{ color: '#94a3b8', fontSize: '1rem', marginTop: '4px' }}>
            Logged in as <strong style={{ color: '#f1f5f9' }}>{user?.fullName || user?.username}</strong> ({user?.role})
          </p>
        </div>

        <button
          onClick={loadDashboardData}
          disabled={loading}
          style={{
            padding: '10px 18px',
            borderRadius: '8px',
            backgroundColor: '#1e293b',
            color: '#38bdf8',
            border: '1px solid #334155',
            fontWeight: 600,
            cursor: 'pointer'
          }}
        >
          {loading ? 'Refreshing...' : '🔄 Refresh Data'}
        </button>
      </div>

      {error && <AlertBanner type="error" message={error} onClose={() => setError(null)} />}
      {success && <AlertBanner type="success" message={success} onClose={() => setSuccess(null)} />}

      {/* KPI Cards */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '16px', marginBottom: '32px' }}>
        <div style={{ backgroundColor: '#1e293b', padding: '20px', borderRadius: '12px', border: '1px solid #334155' }}>
          <div style={{ color: '#94a3b8', fontSize: '0.85rem', fontWeight: 600, textTransform: 'uppercase' }}>Resort Properties</div>
          <div style={{ color: '#f8fafc', fontSize: '2.2rem', fontWeight: 800, margin: '8px 0' }}>{properties.length}</div>
          <div style={{ color: '#38bdf8', fontSize: '0.8rem' }}>Active hospitality destinations</div>
        </div>

        <div style={{ backgroundColor: '#1e293b', padding: '20px', borderRadius: '12px', border: '1px solid #334155' }}>
          <div style={{ color: '#94a3b8', fontSize: '0.85rem', fontWeight: 600, textTransform: 'uppercase' }}>Physical Rooms</div>
          <div style={{ color: '#f8fafc', fontSize: '2.2rem', fontWeight: 800, margin: '8px 0' }}>{rooms.length}</div>
          <div style={{ color: '#10b981', fontSize: '0.8rem' }}>
            {totalActiveRooms} Active • <span style={{ color: '#f59e0b' }}>{totalMaintenanceRooms} Maintenance</span>
          </div>
        </div>

        <div style={{ backgroundColor: '#1e293b', padding: '20px', borderRadius: '12px', border: '1px solid #334155' }}>
          <div style={{ color: '#94a3b8', fontSize: '0.85rem', fontWeight: 600, textTransform: 'uppercase' }}>Total Reservations</div>
          <div style={{ color: '#f8fafc', fontSize: '2.2rem', fontWeight: 800, margin: '8px 0' }}>{bookings.length}</div>
          <div style={{ color: '#38bdf8', fontSize: '0.8rem' }}>
            {totalConfirmedBookings} Confirmed • <span style={{ color: '#ef4444' }}>{totalCancelledBookings} Cancelled</span>
          </div>
        </div>

        {isAdmin && (
          <div style={{ backgroundColor: '#1e293b', padding: '20px', borderRadius: '12px', border: '1px solid #334155' }}>
            <div style={{ color: '#94a3b8', fontSize: '0.85rem', fontWeight: 600, textTransform: 'uppercase' }}>Registered Users</div>
            <div style={{ color: '#f8fafc', fontSize: '2.2rem', fontWeight: 800, margin: '8px 0' }}>{users.length}</div>
            <div style={{ color: '#a855f7', fontSize: '0.8rem' }}>Administrators, Staff, &amp; Guests</div>
          </div>
        )}
      </div>

      {/* Navigation Tabs */}
      <div style={{ display: 'flex', gap: '10px', borderBottom: '1px solid #334155', paddingBottom: '12px', marginBottom: '24px', flexWrap: 'wrap' }}>
        {isAdmin && (
          <button
            onClick={() => setActiveTab('users')}
            style={{
              padding: '10px 18px',
              borderRadius: '8px',
              border: 'none',
              backgroundColor: activeTab === 'users' ? '#7e22ce' : '#1e293b',
              color: '#fff',
              fontWeight: 600,
              cursor: 'pointer'
            }}
          >
            👥 User Management
          </button>
        )}

        <button
          onClick={() => setActiveTab('properties')}
          style={{
            padding: '10px 18px',
            borderRadius: '8px',
            border: 'none',
            backgroundColor: activeTab === 'properties' ? '#2563eb' : '#1e293b',
            color: '#fff',
            fontWeight: 600,
            cursor: 'pointer'
          }}
        >
          🏨 Properties ({properties.length})
        </button>

        <button
          onClick={() => setActiveTab('rooms')}
          style={{
            padding: '10px 18px',
            borderRadius: '8px',
            border: 'none',
            backgroundColor: activeTab === 'rooms' ? '#2563eb' : '#1e293b',
            color: '#fff',
            fontWeight: 600,
            cursor: 'pointer'
          }}
        >
          🛏️ Rooms &amp; Status ({rooms.length})
        </button>

        <button
          onClick={() => setActiveTab('bookings')}
          style={{
            padding: '10px 18px',
            borderRadius: '8px',
            border: 'none',
            backgroundColor: activeTab === 'bookings' ? '#2563eb' : '#1e293b',
            color: '#fff',
            fontWeight: 600,
            cursor: 'pointer'
          }}
        >
          📋 Reservations ({bookings.length})
        </button>

        <button
          onClick={() => setActiveTab('availability')}
          style={{
            padding: '10px 18px',
            borderRadius: '8px',
            border: 'none',
            backgroundColor: activeTab === 'availability' ? '#f59e0b' : '#1e293b',
            color: activeTab === 'availability' ? '#000' : '#fff',
            fontWeight: 700,
            cursor: 'pointer'
          }}
        >
          📅 Availability Inspector
        </button>
      </div>

      {/* TAB CONTENT: USERS (ADMIN ONLY) */}
      {isAdmin && activeTab === 'users' && (
        <div style={{ backgroundColor: '#1e293b', borderRadius: '12px', padding: '24px', border: '1px solid #334155' }}>
          <h2 style={{ fontSize: '1.4rem', color: '#f8fafc', fontWeight: 700, marginBottom: '16px' }}>
            System User Accounts &amp; Access Controls
          </h2>
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
              <thead>
                <tr style={{ borderBottom: '1px solid #334155', color: '#94a3b8', fontSize: '0.85rem' }}>
                  <th style={{ padding: '12px 16px' }}>ID</th>
                  <th style={{ padding: '12px 16px' }}>Username</th>
                  <th style={{ padding: '12px 16px' }}>Full Name</th>
                  <th style={{ padding: '12px 16px' }}>Email</th>
                  <th style={{ padding: '12px 16px' }}>Role</th>
                  <th style={{ padding: '12px 16px' }}>Phone</th>
                </tr>
              </thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id} style={{ borderBottom: '1px solid #334155', color: '#cbd5e1', fontSize: '0.9rem' }}>
                    <td style={{ padding: '12px 16px', color: '#94a3b8' }}>#{u.id}</td>
                    <td style={{ padding: '12px 16px', fontWeight: 600, color: '#f8fafc' }}>{u.username}</td>
                    <td style={{ padding: '12px 16px' }}>{u.fullName}</td>
                    <td style={{ padding: '12px 16px' }}>{u.email}</td>
                    <td style={{ padding: '12px 16px' }}>
                      <span style={{
                        fontSize: '0.75rem',
                        padding: '3px 9px',
                        borderRadius: '999px',
                        fontWeight: 700,
                        backgroundColor: u.role === 'ADMIN' ? '#7e22ce' : u.role === 'STAFF' ? '#1d4ed8' : '#047857',
                        color: '#fff'
                      }}>
                        {u.role}
                      </span>
                    </td>
                    <td style={{ padding: '12px 16px' }}>{u.phone || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* TAB CONTENT: PROPERTIES */}
      {activeTab === 'properties' && (
        <div style={{ backgroundColor: '#1e293b', borderRadius: '12px', padding: '24px', border: '1px solid #334155' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
            <h2 style={{ fontSize: '1.4rem', color: '#f8fafc', fontWeight: 700 }}>
              Hospitality Resort Destinations
            </h2>
            {isAdmin && (
              <Link
                to="/admin/properties"
                style={{
                  backgroundColor: '#7e22ce',
                  color: '#fff',
                  padding: '8px 16px',
                  borderRadius: '6px',
                  textDecoration: 'none',
                  fontSize: '0.85rem',
                  fontWeight: 600
                }}
              >
                + Add New Property
              </Link>
            )}
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: '16px' }}>
            {properties.map((p) => (
              <div key={p.id} style={{ backgroundColor: '#0f172a', padding: '18px', borderRadius: '8px', border: '1px solid #334155' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
                  <span style={{ fontSize: '0.75rem', color: '#38bdf8', fontWeight: 700 }}>{p.code}</span>
                  <span style={{ fontSize: '0.75rem', padding: '2px 8px', borderRadius: '4px', backgroundColor: p.active ? '#065f46' : '#991b1b', color: '#fff' }}>
                    {p.active ? 'ACTIVE' : 'INACTIVE'}
                  </span>
                </div>
                <h3 style={{ color: '#f8fafc', fontSize: '1.1rem', fontWeight: 700, marginBottom: '6px' }}>{p.name}</h3>
                <p style={{ color: '#94a3b8', fontSize: '0.85rem', marginBottom: '10px' }}>📍 {p.city}, {p.state}, {p.country}</p>
                <div style={{ fontSize: '0.8rem', color: '#64748b' }}>
                  📞 {p.contactPhone || 'N/A'} • ✉️ {p.contactEmail || 'N/A'}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB CONTENT: ROOMS & OPERATIONAL STATUS */}
      {activeTab === 'rooms' && (
        <div style={{ backgroundColor: '#1e293b', borderRadius: '12px', padding: '24px', border: '1px solid #334155' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
            <div>
              <h2 style={{ fontSize: '1.4rem', color: '#f8fafc', fontWeight: 700 }}>Physical Rooms &amp; Status Controls</h2>
              <p style={{ color: '#94a3b8', fontSize: '0.85rem' }}>Staff and Admin can toggle room maintenance state to prevent reservations.</p>
            </div>
            {isAdmin && (
              <Link
                to="/admin/rooms"
                style={{
                  backgroundColor: '#7e22ce',
                  color: '#fff',
                  padding: '8px 16px',
                  borderRadius: '6px',
                  textDecoration: 'none',
                  fontSize: '0.85rem',
                  fontWeight: 600
                }}
              >
                + Create Room Unit
              </Link>
            )}
          </div>
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
              <thead>
                <tr style={{ borderBottom: '1px solid #334155', color: '#94a3b8', fontSize: '0.85rem' }}>
                  <th style={{ padding: '12px 16px' }}>Room #</th>
                  <th style={{ padding: '12px 16px' }}>Resort Property</th>
                  <th style={{ padding: '12px 16px' }}>Category</th>
                  <th style={{ padding: '12px 16px' }}>Floor</th>
                  <th style={{ padding: '12px 16px' }}>Current Status</th>
                  <th style={{ padding: '12px 16px' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {rooms.map((r) => (
                  <tr key={r.id} style={{ borderBottom: '1px solid #334155', color: '#cbd5e1', fontSize: '0.9rem' }}>
                    <td style={{ padding: '12px 16px', fontWeight: 700, color: '#f8fafc' }}>Room {r.roomNumber}</td>
                    <td style={{ padding: '12px 16px' }}>{r.propertyName || `Property #${r.propertyId}`}</td>
                    <td style={{ padding: '12px 16px' }}>{r.roomTypeName || `Type #${r.roomTypeId}`}</td>
                    <td style={{ padding: '12px 16px' }}>Floor {r.floor}</td>
                    <td style={{ padding: '12px 16px' }}>
                      <span style={{
                        fontSize: '0.75rem',
                        padding: '3px 8px',
                        borderRadius: '4px',
                        fontWeight: 700,
                        backgroundColor: r.status === 'ACTIVE' ? '#065f46' : r.status === 'MAINTENANCE' ? '#92400e' : '#991b1b',
                        color: '#fff'
                      }}>
                        {r.status}
                      </span>
                    </td>
                    <td style={{ padding: '12px 16px' }}>
                      <button
                        onClick={() => handleToggleRoomStatus(r.id, r.status)}
                        disabled={updatingRoomId === r.id}
                        style={{
                          padding: '5px 12px',
                          borderRadius: '6px',
                          fontSize: '0.8rem',
                          fontWeight: 600,
                          cursor: 'pointer',
                          backgroundColor: r.status === 'ACTIVE' ? '#d97706' : '#059669',
                          color: '#fff',
                          border: 'none'
                        }}
                      >
                        {updatingRoomId === r.id ? 'Updating...' : r.status === 'ACTIVE' ? 'Set Maintenance' : 'Set Active'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* TAB CONTENT: RESERVATIONS */}
      {activeTab === 'bookings' && (
        <div style={{ backgroundColor: '#1e293b', borderRadius: '12px', padding: '24px', border: '1px solid #334155' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
            <h2 style={{ fontSize: '1.4rem', color: '#f8fafc', fontWeight: 700 }}>Global Reservation Master Ledger</h2>
            <Link
              to="/admin/bookings"
              style={{
                backgroundColor: '#2563eb',
                color: '#fff',
                padding: '8px 16px',
                borderRadius: '6px',
                textDecoration: 'none',
                fontSize: '0.85rem',
                fontWeight: 600
              }}
            >
              Full Reservation Manager →
            </Link>
          </div>
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
              <thead>
                <tr style={{ borderBottom: '1px solid #334155', color: '#94a3b8', fontSize: '0.85rem' }}>
                  <th style={{ padding: '12px 16px' }}>Reference</th>
                  <th style={{ padding: '12px 16px' }}>Guest Name</th>
                  <th style={{ padding: '12px 16px' }}>Room #</th>
                  <th style={{ padding: '12px 16px' }}>Dates</th>
                  <th style={{ padding: '12px 16px' }}>Total Amount</th>
                  <th style={{ padding: '12px 16px' }}>Status</th>
                </tr>
              </thead>
              <tbody>
                {bookings.slice(0, 10).map((b) => (
                  <tr key={b.id} style={{ borderBottom: '1px solid #334155', color: '#cbd5e1', fontSize: '0.9rem' }}>
                    <td style={{ padding: '12px 16px', fontWeight: 700, color: '#38bdf8' }}>{b.bookingReference}</td>
                    <td style={{ padding: '12px 16px' }}>{b.guestName}</td>
                    <td style={{ padding: '12px 16px' }}>Room {b.roomNumber || b.roomId}</td>
                    <td style={{ padding: '12px 16px' }}>{b.checkInDate} → {b.checkOutDate}</td>
                    <td style={{ padding: '12px 16px', fontWeight: 600, color: '#10b981' }}>${b.totalAmount}</td>
                    <td style={{ padding: '12px 16px' }}>
                      <span style={{
                        fontSize: '0.75rem',
                        padding: '3px 8px',
                        borderRadius: '4px',
                        fontWeight: 700,
                        backgroundColor: b.status === 'CONFIRMED' ? '#065f46' : b.status === 'CANCELLED' ? '#991b1b' : '#334155',
                        color: '#fff'
                      }}>
                        {b.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* TAB CONTENT: AVAILABILITY INSPECTOR */}
      {activeTab === 'availability' && (
        <div style={{ backgroundColor: '#1e293b', borderRadius: '12px', padding: '24px', border: '1px solid #334155' }}>
          <h2 style={{ fontSize: '1.4rem', color: '#f8fafc', fontWeight: 700, marginBottom: '6px' }}>
            Live Inventory &amp; Availability Inspector
          </h2>
          <p style={{ color: '#94a3b8', fontSize: '0.9rem', marginBottom: '20px' }}>
            Verify real-time availability calculation directly through API Gateway and Booking Service.
          </p>

          <form onSubmit={handleCheckAvailability} style={{ display: 'flex', gap: '14px', flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: '24px' }}>
            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', color: '#cbd5e1', marginBottom: '6px' }}>Property</label>
              <select
                value={inspectPropertyId}
                onChange={(e) => setInspectPropertyId(e.target.value)}
                style={{ padding: '9px 14px', borderRadius: '6px', backgroundColor: '#0f172a', border: '1px solid #334155', color: '#fff' }}
              >
                {properties.map((p) => (
                  <option key={p.id} value={p.id}>{p.name}</option>
                ))}
              </select>
            </div>

            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', color: '#cbd5e1', marginBottom: '6px' }}>Check-In Date</label>
              <input
                type="date"
                value={inspectCheckIn}
                onChange={(e) => setInspectCheckIn(e.target.value)}
                style={{ padding: '8px 12px', borderRadius: '6px', backgroundColor: '#0f172a', border: '1px solid #334155', color: '#fff' }}
              />
            </div>

            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', color: '#cbd5e1', marginBottom: '6px' }}>Check-Out Date</label>
              <input
                type="date"
                value={inspectCheckOut}
                onChange={(e) => setInspectCheckOut(e.target.value)}
                style={{ padding: '8px 12px', borderRadius: '6px', backgroundColor: '#0f172a', border: '1px solid #334155', color: '#fff' }}
              />
            </div>

            <button
              type="submit"
              disabled={inspecting}
              style={{
                padding: '9px 20px',
                borderRadius: '6px',
                backgroundColor: '#f59e0b',
                color: '#000',
                border: 'none',
                fontWeight: 700,
                cursor: 'pointer'
              }}
            >
              {inspecting ? 'Calculating...' : 'Inspect Availability'}
            </button>
          </form>

          {availableRooms && (
            <div>
              <h3 style={{ fontSize: '1.1rem', color: '#38bdf8', marginBottom: '12px' }}>
                Found {availableRooms.length} Available Physical Room(s)
              </h3>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: '14px' }}>
                {availableRooms.map((ar) => (
                  <div key={ar.roomId} style={{ backgroundColor: '#0f172a', padding: '16px', borderRadius: '8px', border: '1px solid #334155' }}>
                    <div style={{ color: '#f8fafc', fontWeight: 700, fontSize: '1.05rem' }}>Room #{ar.roomNumber}</div>
                    <div style={{ color: '#94a3b8', fontSize: '0.85rem' }}>{ar.roomTypeName} • Floor {ar.floor}</div>
                    <div style={{ color: '#10b981', fontWeight: 700, marginTop: '8px' }}>${ar.totalPrice} ({ar.totalNights} nights)</div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
