import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { api } from '../services/api';
import { AlertBanner } from '../components/AlertBanner';

export function MyBookingsPage() {
  const { user } = useAuth();
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [successMessage, setSuccessMessage] = useState(null);
  const [cancellingId, setCancellingId] = useState(null);

  useEffect(() => {
    if (user?.id) {
      loadBookings();
    }
  }, [user]);

  const loadBookings = async () => {
    try {
      setLoading(true);
      const data = await api.bookings.getByUserId(user.id);
      setBookings(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleCancel = async (bookingId, reference) => {
    const reason = window.prompt(`Please confirm cancellation for reservation ${reference}.\nOptional: Enter cancellation reason (e.g., Schedule change, flight delay):`);
    if (reason === null) {
      return; // User cancelled prompt
    }

    setCancellingId(bookingId);
    setError(null);
    setSuccessMessage(null);

    try {
      const updated = await api.bookings.cancel(bookingId, reason || 'Guest requested cancellation');
      setSuccessMessage(`Reservation ${reference} was successfully cancelled. Room inventory has been restored immediately.`);
      // Update state in place
      setBookings((prev) =>
        prev.map((b) => (b.id === bookingId ? { ...b, status: 'CANCELLED', cancellationReason: reason || 'Guest requested cancellation' } : b))
      );
    } catch (err) {
      setError(err.message || 'Failed to cancel reservation');
    } finally {
      setCancellingId(null);
    }
  };

  return (
    <div style={{ maxWidth: '1100px', margin: '0 auto', padding: '40px 20px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '16px', marginBottom: '28px' }}>
        <div>
          <h1 style={{ fontSize: '2.2rem', color: '#f8fafc', fontWeight: 800, marginBottom: '6px' }}>
            My Resort Reservations
          </h1>
          <p style={{ color: '#94a3b8' }}>
            Manage your booked stays, check reservation status, and view booking references
          </p>
        </div>
        <Link
          to="/availability"
          style={{
            backgroundColor: '#2563eb',
            color: '#fff',
            padding: '10px 20px',
            borderRadius: '8px',
            textDecoration: 'none',
            fontWeight: 600,
            fontSize: '0.9rem'
          }}
        >
          + Book Another Stay
        </Link>
      </div>

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />
      <AlertBanner type="success" message={successMessage} onClose={() => setSuccessMessage(null)} />

      {loading ? (
        <div style={{ textAlign: 'center', padding: '60px', color: '#94a3b8' }}>
          Querying your reservations from Booking Service via Gateway...
        </div>
      ) : bookings.length === 0 ? (
        <div style={{
          backgroundColor: '#1e293b',
          border: '1px solid #334155',
          borderRadius: '16px',
          padding: '60px 20px',
          textAlign: 'center'
        }}>
          <span style={{ fontSize: '3rem', display: 'block', marginBottom: '14px' }}>🌴</span>
          <h3 style={{ color: '#f8fafc', fontSize: '1.3rem', marginBottom: '8px' }}>No Active or Past Reservations</h3>
          <p style={{ color: '#94a3b8', marginBottom: '24px' }}>You haven't reserved any accommodations with Starlight Stays &amp; Resorts yet.</p>
          <Link
            to="/availability"
            style={{
              backgroundColor: '#f59e0b',
              color: '#0f172a',
              padding: '12px 24px',
              borderRadius: '8px',
              textDecoration: 'none',
              fontWeight: 700
            }}
          >
            Find an Available Room
          </Link>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
          {bookings.map((b) => (
            <div
              key={b.id}
              style={{
                backgroundColor: '#1e293b',
                border: '1px solid #334155',
                borderRadius: '14px',
                padding: '24px',
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))',
                gap: '20px',
                alignItems: 'center',
                boxShadow: '0 6px 14px rgba(0,0,0,0.25)'
              }}
            >
              <div>
                <span style={{
                  padding: '3px 8px',
                  borderRadius: '6px',
                  fontSize: '0.72rem',
                  fontWeight: 700,
                  backgroundColor: b.status === 'CONFIRMED' ? '#064e3b' : '#450a0a',
                  color: b.status === 'CONFIRMED' ? '#6ee7b7' : '#fca5a5'
                }}>
                  {b.status}
                </span>
                <div style={{ color: '#38bdf8', fontSize: '1.05rem', fontWeight: 800, marginTop: '6px' }}>
                  {b.bookingReference}
                </div>
                <div style={{ fontSize: '0.75rem', color: '#64748b' }}>
                  Booked on: {new Date(b.createdAt).toLocaleDateString()}
                </div>
              </div>

              <div>
                <div style={{ color: '#f8fafc', fontWeight: 700, fontSize: '0.95rem' }}>
                  {b.propertyName || `Property #${b.propertyId}`}
                </div>
                <div style={{ color: '#94a3b8', fontSize: '0.85rem' }}>
                  Room {b.roomNumber || b.roomId} • {b.roomTypeName || 'Deluxe'}
                </div>
              </div>

              <div>
                <div style={{ fontSize: '0.8rem', color: '#94a3b8' }}>Dates ({b.totalNights} nights)</div>
                <div style={{ color: '#f8fafc', fontSize: '0.9rem', fontWeight: 600 }}>
                  {b.checkInDate} → {b.checkOutDate}
                </div>
              </div>

              <div>
                <div style={{ fontSize: '0.8rem', color: '#94a3b8' }}>Total Amount</div>
                <div style={{ color: '#f59e0b', fontSize: '1.25rem', fontWeight: 800 }}>
                  ${b.totalAmount}
                </div>
              </div>

              <div style={{ textAlign: 'right' }}>
                {b.status === 'CONFIRMED' ? (
                  <button
                    onClick={() => handleCancel(b.id, b.bookingReference)}
                    disabled={cancellingId === b.id}
                    style={{
                      backgroundColor: '#7f1d1d',
                      color: '#fca5a5',
                      border: '1px solid #991b1b',
                      padding: '8px 16px',
                      borderRadius: '6px',
                      fontSize: '0.85rem',
                      fontWeight: 600,
                      cursor: cancellingId === b.id ? 'not-allowed' : 'pointer'
                    }}
                  >
                    {cancellingId === b.id ? 'Cancelling...' : 'Cancel Reservation'}
                  </button>
                ) : (
                  <span style={{ fontSize: '0.85rem', color: '#64748b', fontStyle: 'italic' }}>
                    Inventory Released
                  </span>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
