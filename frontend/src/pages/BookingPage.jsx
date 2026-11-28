import React, { useState, useEffect } from 'react';
import { useSearchParams, useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { api } from '../services/api';
import { AlertBanner } from '../components/AlertBanner';

export function BookingPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { user, isAuthenticated } = useAuth();

  const propertyId = searchParams.get('propertyId');
  const roomId = searchParams.get('roomId');
  const roomTypeId = searchParams.get('roomTypeId');
  const checkIn = searchParams.get('checkIn');
  const checkOut = searchParams.get('checkOut');

  const [roomDetails, setRoomDetails] = useState(null);
  const [propertyDetails, setPropertyDetails] = useState(null);
  const [roomTypeDetails, setRoomTypeDetails] = useState(null);

  const [guestName, setGuestName] = useState(user?.fullName || '');
  const [guestEmail, setGuestEmail] = useState(user?.email || '');
  const [guestPhone, setGuestPhone] = useState(user?.phone || '');
  const [numberOfGuests, setNumberOfGuests] = useState(2);

  const [loading, setLoading] = useState(false);
  const [fetchingRoom, setFetchingRoom] = useState(true);
  const [error, setError] = useState(null);
  const [conflictError, setConflictError] = useState(null);
  const [confirmedBooking, setConfirmedBooking] = useState(null);

  useEffect(() => {
    if (user) {
      if (!guestName) setGuestName(user.fullName || '');
      if (!guestEmail) setGuestEmail(user.email || '');
      if (!guestPhone) setGuestPhone(user.phone || '');
    }
  }, [user]);

  useEffect(() => {
    if (!roomId || !propertyId || !roomTypeId) {
      setError('Incomplete booking parameters. Please select a room from the availability search.');
      setFetchingRoom(false);
      return;
    }

    const fetchMeta = async () => {
      try {
        setFetchingRoom(true);
        const [roomData, propData, rtData] = await Promise.all([
          api.rooms.getById(roomId),
          api.properties.getById(propertyId),
          api.roomTypes.getById(roomTypeId),
        ]);
        setRoomDetails(roomData);
        setPropertyDetails(propData);
        setRoomTypeDetails(rtData);
      } catch (err) {
        setError(err.message);
      } finally {
        setFetchingRoom(false);
      }
    };

    fetchMeta();
  }, [roomId, propertyId, roomTypeId]);

  const nights = (checkIn && checkOut)
    ? Math.max(1, Math.round((new Date(checkOut) - new Date(checkIn)) / (1000 * 60 * 60 * 24)))
    : 1;

  const totalEstimate = roomTypeDetails
    ? (Number(roomTypeDetails.basePrice) * nights).toFixed(2)
    : '0.00';

  const handleBookingSubmit = async (e) => {
    e.preventDefault();
    if (!isAuthenticated) {
      navigate('/login', { state: { from: { pathname: window.location.pathname + window.location.search } } });
      return;
    }

    setError(null);
    setConflictError(null);
    setLoading(true);

    try {
      const payload = {
        userId: user.id,
        propertyId: Number(propertyId),
        roomTypeId: Number(roomTypeId),
        roomId: Number(roomId),
        checkInDate: checkIn,
        checkOutDate: checkOut,
        guestName,
        guestEmail,
        guestPhone,
        numberOfGuests: Number(numberOfGuests),
      };

      const response = await api.bookings.create(payload);
      setConfirmedBooking(response);
    } catch (err) {
      if (err.status === 409 || (err.message && err.message.toLowerCase().includes('conflict'))) {
        setConflictError(err.message);
      } else {
        setError(err.message);
      }
    } finally {
      setLoading(false);
    }
  };

  if (confirmedBooking) {
    return (
      <div style={{ maxWidth: '650px', margin: '60px auto', padding: '0 20px' }}>
        <div style={{
          backgroundColor: '#1e293b',
          border: '1px solid #16a34a',
          borderRadius: '16px',
          padding: '40px',
          textAlign: 'center',
          boxShadow: '0 20px 40px rgba(0,0,0,0.5)'
        }}>
          <div style={{ fontSize: '3.5rem', marginBottom: '16px' }}>🎉</div>
          <h2 style={{ color: '#86efac', fontSize: '2rem', fontWeight: 800, marginBottom: '8px' }}>
            Reservation Confirmed!
          </h2>
          <p style={{ color: '#cbd5e1', fontSize: '1rem', marginBottom: '24px' }}>
            Your reservation has been processed and secured across our distributed microservices.
          </p>

          <div style={{
            backgroundColor: '#0f172a',
            border: '1px dashed #334155',
            borderRadius: '12px',
            padding: '24px',
            textAlign: 'left',
            marginBottom: '30px'
          }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', borderBottom: '1px solid #1e293b', paddingBottom: '12px', marginBottom: '12px' }}>
              <span style={{ color: '#94a3b8' }}>Booking Reference:</span>
              <strong style={{ color: '#38bdf8', fontSize: '1.1rem', letterSpacing: '1px' }}>
                {confirmedBooking.bookingReference}
              </strong>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '8px' }}>
              <span style={{ color: '#94a3b8' }}>Resort:</span>
              <span style={{ color: '#f8fafc', fontWeight: 600 }}>{propertyDetails?.name}</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '8px' }}>
              <span style={{ color: '#94a3b8' }}>Room:</span>
              <span style={{ color: '#f8fafc' }}>Room {roomDetails?.roomNumber} ({roomTypeDetails?.name})</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '8px' }}>
              <span style={{ color: '#94a3b8' }}>Stay Dates:</span>
              <span style={{ color: '#f8fafc' }}>{confirmedBooking.checkInDate} to {confirmedBooking.checkOutDate} ({nights} nights)</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '8px' }}>
              <span style={{ color: '#94a3b8' }}>Guest:</span>
              <span style={{ color: '#f8fafc' }}>{confirmedBooking.guestName}</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', borderTop: '1px solid #1e293b', paddingTop: '12px', marginTop: '12px' }}>
              <span style={{ color: '#cbd5e1', fontWeight: 700 }}>Total Billed:</span>
              <strong style={{ color: '#f59e0b', fontSize: '1.2rem' }}>${confirmedBooking.totalAmount}</strong>
            </div>
          </div>

          <div style={{ display: 'flex', gap: '14px', justifyContent: 'center' }}>
            <Link
              to="/my-bookings"
              style={{
                backgroundColor: '#2563eb',
                color: '#fff',
                padding: '12px 24px',
                borderRadius: '8px',
                textDecoration: 'none',
                fontWeight: 600
              }}
            >
              Go to My Reservations
            </Link>
            <Link
              to="/availability"
              style={{
                backgroundColor: 'transparent',
                color: '#cbd5e1',
                border: '1px solid #475569',
                padding: '12px 24px',
                borderRadius: '8px',
                textDecoration: 'none',
                fontWeight: 600
              }}
            >
              Book Another Room
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div style={{ maxWidth: '900px', margin: '40px auto', padding: '0 20px' }}>
      <div style={{ marginBottom: '28px' }}>
        <h1 style={{ fontSize: '2.2rem', color: '#f8fafc', fontWeight: 800, marginBottom: '6px' }}>
          Confirm Your Reservation
        </h1>
        <p style={{ color: '#94a3b8' }}>
          Review accommodation details and enter guest information to complete your booking.
        </p>
      </div>

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />
      <AlertBanner type="conflict" message={conflictError} onClose={() => setConflictError(null)} />

      {!isAuthenticated && (
        <div style={{
          backgroundColor: '#451a03',
          border: '1px solid #d97706',
          borderRadius: '12px',
          padding: '16px 20px',
          marginBottom: '24px',
          color: '#fef3c7',
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center'
        }}>
          <div>
            <strong>Sign-in Required:</strong> You are currently browsing as a guest. Please sign in to securely bind this booking to your profile.
          </div>
          <Link
            to="/login"
            state={{ from: { pathname: window.location.pathname + window.location.search } }}
            style={{
              backgroundColor: '#f59e0b',
              color: '#0f172a',
              padding: '8px 16px',
              borderRadius: '6px',
              textDecoration: 'none',
              fontWeight: 700,
              fontSize: '0.85rem'
            }}
          >
            Sign In Now
          </Link>
        </div>
      )}

      {fetchingRoom ? (
        <div style={{ textAlign: 'center', padding: '60px', color: '#94a3b8' }}>
          Loading accommodation specifications...
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(350px, 1fr))', gap: '30px' }}>
          {/* Reservation Summary Card */}
          <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '16px', padding: '28px', height: 'fit-content' }}>
            <h3 style={{ color: '#38bdf8', fontSize: '1.2rem', fontWeight: 700, marginBottom: '16px', borderBottom: '1px solid #334155', paddingBottom: '10px' }}>
              Stay Summary
            </h3>

            <div style={{ marginBottom: '16px' }}>
              <div style={{ fontSize: '0.8rem', color: '#64748b', textTransform: 'uppercase' }}>Resort Destination</div>
              <div style={{ color: '#f8fafc', fontSize: '1.15rem', fontWeight: 700 }}>{propertyDetails?.name}</div>
              <div style={{ color: '#94a3b8', fontSize: '0.85rem' }}>{propertyDetails?.city}, {propertyDetails?.country}</div>
            </div>

            <div style={{ marginBottom: '16px' }}>
              <div style={{ fontSize: '0.8rem', color: '#64748b', textTransform: 'uppercase' }}>Selected Room Unit</div>
              <div style={{ color: '#f8fafc', fontSize: '1.1rem', fontWeight: 600 }}>Room {roomDetails?.roomNumber} (Floor {roomDetails?.floor})</div>
              <div style={{ color: '#38bdf8', fontSize: '0.85rem' }}>{roomTypeDetails?.name}</div>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px', marginBottom: '20px' }}>
              <div style={{ backgroundColor: '#0f172a', padding: '10px', borderRadius: '8px', border: '1px solid #334155' }}>
                <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>Check-In</div>
                <div style={{ color: '#f8fafc', fontWeight: 700, fontSize: '0.9rem' }}>{checkIn}</div>
              </div>
              <div style={{ backgroundColor: '#0f172a', padding: '10px', borderRadius: '8px', border: '1px solid #334155' }}>
                <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>Check-Out</div>
                <div style={{ color: '#f8fafc', fontWeight: 700, fontSize: '0.9rem' }}>{checkOut}</div>
              </div>
            </div>

            <div style={{ borderTop: '1px solid #334155', paddingTop: '16px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '6px', fontSize: '0.9rem', color: '#94a3b8' }}>
                <span>${roomTypeDetails?.basePrice} × {nights} Night(s)</span>
                <span>${totalEstimate}</span>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '1.2rem', fontWeight: 800, color: '#f59e0b', marginTop: '10px' }}>
                <span>Estimated Total:</span>
                <span>${totalEstimate}</span>
              </div>
            </div>
          </div>

          {/* Guest Checkout Form */}
          <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '16px', padding: '28px' }}>
            <h3 style={{ color: '#f8fafc', fontSize: '1.2rem', fontWeight: 700, marginBottom: '20px' }}>
              Guest &amp; Contact Information
            </h3>

            <form onSubmit={handleBookingSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
              <div>
                <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>
                  Full Name *
                </label>
                <input
                  type="text"
                  required
                  value={guestName}
                  onChange={(e) => setGuestName(e.target.value)}
                  placeholder="e.g. Alice Walker"
                  style={{
                    width: '100%',
                    padding: '10px 14px',
                    borderRadius: '8px',
                    border: '1px solid #475569',
                    backgroundColor: '#0f172a',
                    color: '#f8fafc',
                    fontSize: '0.95rem'
                  }}
                />
              </div>

              <div>
                <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>
                  Email Address *
                </label>
                <input
                  type="email"
                  required
                  value={guestEmail}
                  onChange={(e) => setGuestEmail(e.target.value)}
                  placeholder="alice@example.com"
                  style={{
                    width: '100%',
                    padding: '10px 14px',
                    borderRadius: '8px',
                    border: '1px solid #475569',
                    backgroundColor: '#0f172a',
                    color: '#f8fafc',
                    fontSize: '0.95rem'
                  }}
                />
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                <div>
                  <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>
                    Phone Number
                  </label>
                  <input
                    type="text"
                    value={guestPhone}
                    onChange={(e) => setGuestPhone(e.target.value)}
                    placeholder="+1-555-0102"
                    style={{
                      width: '100%',
                      padding: '10px 14px',
                      borderRadius: '8px',
                      border: '1px solid #475569',
                      backgroundColor: '#0f172a',
                      color: '#f8fafc',
                      fontSize: '0.95rem'
                    }}
                  />
                </div>

                <div>
                  <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>
                    Guests
                  </label>
                  <input
                    type="number"
                    min={1}
                    max={10}
                    value={numberOfGuests}
                    onChange={(e) => setNumberOfGuests(e.target.value)}
                    style={{
                      width: '100%',
                      padding: '10px 14px',
                      borderRadius: '8px',
                      border: '1px solid #475569',
                      backgroundColor: '#0f172a',
                      color: '#f8fafc',
                      fontSize: '0.95rem'
                    }}
                  />
                </div>
              </div>

              <button
                type="submit"
                disabled={loading}
                style={{
                  marginTop: '12px',
                  backgroundColor: '#f59e0b',
                  color: '#0f172a',
                  padding: '14px',
                  borderRadius: '8px',
                  border: 'none',
                  fontSize: '1rem',
                  fontWeight: 700,
                  cursor: loading ? 'not-allowed' : 'pointer',
                  opacity: loading ? 0.7 : 1,
                  boxShadow: '0 4px 14px rgba(245, 158, 11, 0.4)'
                }}
              >
                {loading ? 'Submitting to Booking Service...' : '🔒 Confirm & Lock Reservation'}
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
