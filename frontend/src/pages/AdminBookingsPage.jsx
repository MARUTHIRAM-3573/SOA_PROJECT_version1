import React, { useState, useEffect } from 'react';
import { api } from '../services/api';
import { AlertBanner } from '../components/AlertBanner';

export function AdminBookingsPage() {
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState(null);
  const [filterStatus, setFilterStatus] = useState('ALL');
  const [searchTerm, setSearchTerm] = useState('');
  const [cancellingId, setCancellingId] = useState(null);

  useEffect(() => {
    loadBookings();
  }, []);

  const loadBookings = async () => {
    try {
      setLoading(true);
      const data = await api.bookings.getAll();
      setBookings(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleCancel = async (id, ref) => {
    const reason = window.prompt(`Cancel reservation ${ref}? Room will immediately return to available inventory.\nOptional reason:`);
    if (reason === null) {
      return;
    }

    setCancellingId(id);
    setError(null);
    setSuccess(null);

    try {
      await api.bookings.cancel(id, reason || 'Cancelled by staff/admin');
      setSuccess(`Reservation ${ref} successfully cancelled.`);
      setBookings((prev) =>
        prev.map((b) => (b.id === id ? { ...b, status: 'CANCELLED', cancellationReason: reason || 'Cancelled by staff/admin' } : b))
      );
    } catch (err) {
      setError(err.message || 'Failed to cancel reservation');
    } finally {
      setCancellingId(null);
    }
  };

  const filtered = bookings.filter((b) => {
    const matchesStatus = filterStatus === 'ALL' || b.status === filterStatus;
    const matchesSearch =
      b.bookingReference.toLowerCase().includes(searchTerm.toLowerCase()) ||
      b.guestName.toLowerCase().includes(searchTerm.toLowerCase()) ||
      b.guestEmail.toLowerCase().includes(searchTerm.toLowerCase());
    return matchesStatus && matchesSearch;
  });

  return (
    <div style={{ maxWidth: '1200px', margin: '0 auto', padding: '40px 20px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '16px', marginBottom: '24px' }}>
        <div>
          <span style={{ fontSize: '0.8rem', color: '#c084fc', textTransform: 'uppercase', fontWeight: 700, letterSpacing: '1px' }}>
            Staff &amp; Admin Operations
          </span>
          <h1 style={{ fontSize: '2.2rem', color: '#f8fafc', fontWeight: 800, marginTop: '4px' }}>
            Global Reservation Roster
          </h1>
        </div>

        <div style={{ display: 'flex', gap: '12px' }}>
          <input
            type="text"
            placeholder="🔍 Search reference or guest..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            style={{
              padding: '9px 14px',
              borderRadius: '8px',
              border: '1px solid #475569',
              backgroundColor: '#1e293b',
              color: '#f8fafc',
              fontSize: '0.9rem'
            }}
          />

          <select
            value={filterStatus}
            onChange={(e) => setFilterStatus(e.target.value)}
            style={{
              padding: '9px 14px',
              borderRadius: '8px',
              border: '1px solid #475569',
              backgroundColor: '#1e293b',
              color: '#f8fafc',
              fontSize: '0.9rem'
            }}
          >
            <option value="ALL">All Statuses</option>
            <option value="CONFIRMED">CONFIRMED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
        </div>
      </div>

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />
      <AlertBanner type="success" message={success} onClose={() => setSuccess(null)} />

      {loading ? (
        <div style={{ textAlign: 'center', padding: '60px', color: '#94a3b8' }}>
          Loading master reservations roster...
        </div>
      ) : filtered.length === 0 ? (
        <div style={{ textAlign: 'center', padding: '60px', backgroundColor: '#1e293b', borderRadius: '12px' }}>
          <p style={{ color: '#94a3b8' }}>No reservations match the specified filters.</p>
        </div>
      ) : (
        <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '12px', overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: '0.9rem' }}>
            <thead>
              <tr style={{ backgroundColor: '#0f172a', borderBottom: '1px solid #334155', color: '#94a3b8' }}>
                <th style={{ padding: '14px 18px' }}>Reference</th>
                <th style={{ padding: '14px 18px' }}>Guest</th>
                <th style={{ padding: '14px 18px' }}>Dates</th>
                <th style={{ padding: '14px 18px' }}>Room / Resort</th>
                <th style={{ padding: '14px 18px' }}>Total</th>
                <th style={{ padding: '14px 18px' }}>Status</th>
                <th style={{ padding: '14px 18px', textAlign: 'right' }}>Action</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((b) => (
                <tr key={b.id} style={{ borderBottom: '1px solid #334155' }}>
                  <td style={{ padding: '14px 18px', color: '#38bdf8', fontWeight: 800 }}>
                    {b.bookingReference}
                  </td>
                  <td style={{ padding: '14px 18px' }}>
                    <div style={{ color: '#f8fafc', fontWeight: 600 }}>{b.guestName}</div>
                    <div style={{ color: '#64748b', fontSize: '0.8rem' }}>{b.guestEmail}</div>
                  </td>
                  <td style={{ padding: '14px 18px', color: '#cbd5e1', fontSize: '0.85rem' }}>
                    {b.checkInDate} → {b.checkOutDate} ({b.totalNights} nights)
                  </td>
                  <td style={{ padding: '14px 18px' }}>
                    <div style={{ color: '#f8fafc' }}>Room {b.roomNumber || b.roomId}</div>
                    <div style={{ color: '#94a3b8', fontSize: '0.8rem' }}>{b.propertyName || `Property #${b.propertyId}`}</div>
                  </td>
                  <td style={{ padding: '14px 18px', color: '#f59e0b', fontWeight: 800 }}>
                    ${b.totalAmount}
                  </td>
                  <td style={{ padding: '14px 18px' }}>
                    <span style={{
                      padding: '3px 8px',
                      borderRadius: '999px',
                      fontSize: '0.72rem',
                      fontWeight: 700,
                      backgroundColor: b.status === 'CONFIRMED' ? '#064e3b' : '#450a0a',
                      color: b.status === 'CONFIRMED' ? '#6ee7b7' : '#fca5a5'
                    }}>
                      {b.status}
                    </span>
                  </td>
                  <td style={{ padding: '14px 18px', textAlign: 'right' }}>
                    {b.status === 'CONFIRMED' ? (
                      <button
                        onClick={() => handleCancel(b.id, b.bookingReference)}
                        disabled={cancellingId === b.id}
                        style={{
                          backgroundColor: '#7f1d1d',
                          color: '#fca5a5',
                          border: '1px solid #991b1b',
                          padding: '6px 12px',
                          borderRadius: '6px',
                          fontSize: '0.8rem',
                          fontWeight: 600,
                          cursor: cancellingId === b.id ? 'not-allowed' : 'pointer'
                        }}
                      >
                        {cancellingId === b.id ? 'Cancelling...' : 'Cancel'}
                      </button>
                    ) : (
                      <span style={{ fontSize: '0.8rem', color: '#64748b' }}>Cancelled</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
