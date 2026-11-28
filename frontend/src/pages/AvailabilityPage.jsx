import React, { useState, useEffect } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import { api } from '../services/api';
import { AlertBanner } from '../components/AlertBanner';

export function AvailabilityPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  // Tomorrow as default checkIn, 3 days later as default checkOut
  const tomorrow = new Date();
  tomorrow.setDate(tomorrow.getDate() + 1);
  const defaultCheckIn = tomorrow.toISOString().split('T')[0];

  const fourDaysLater = new Date();
  fourDaysLater.setDate(fourDaysLater.getDate() + 4);
  const defaultCheckOut = fourDaysLater.toISOString().split('T')[0];

  const [properties, setProperties] = useState([]);
  const [propertyId, setPropertyId] = useState(searchParams.get('propertyId') || '');
  const [checkInDate, setCheckInDate] = useState(searchParams.get('checkIn') || defaultCheckIn);
  const [checkOutDate, setCheckOutDate] = useState(searchParams.get('checkOut') || defaultCheckOut);

  const [availableRooms, setAvailableRooms] = useState([]);
  const [searched, setSearched] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    loadProperties();
  }, []);

  const loadProperties = async () => {
    try {
      const data = await api.properties.getAll(true);
      setProperties(data);
      if (!propertyId && data.length > 0) {
        setPropertyId(String(data[0].id));
      }
    } catch (err) {
      setError(err.message);
    }
  };

  const handleSearch = async (e) => {
    if (e) e.preventDefault();
    if (!propertyId) {
      setError('Please select a property');
      return;
    }

    setError(null);
    setLoading(true);
    setSearched(true);

    try {
      const results = await api.availability.check(propertyId, checkInDate, checkOutDate);
      setAvailableRooms(results);
    } catch (err) {
      setError(err.message);
      setAvailableRooms([]);
    } finally {
      setLoading(false);
    }
  };

  // Run initial search once properties are loaded if query params were passed
  useEffect(() => {
    if (propertyId) {
      handleSearch();
    }
  }, [propertyId]);

  const handleBookNow = (room) => {
    navigate(
      `/booking?propertyId=${propertyId}&roomId=${room.roomId}&roomTypeId=${room.roomTypeId}&checkIn=${checkInDate}&checkOut=${checkOutDate}`
    );
  };

  return (
    <div style={{ maxWidth: '1100px', margin: '0 auto', padding: '40px 20px' }}>
      <div style={{ marginBottom: '30px' }}>
        <h1 style={{ fontSize: '2.4rem', color: '#f8fafc', fontWeight: 800, marginBottom: '8px' }}>
          Check Live Room Availability
        </h1>
        <p style={{ color: '#94a3b8', fontSize: '1.05rem' }}>
          Select dates to calculate real-time available physical rooms across our multi-property network.
        </p>
      </div>

      {/* Date Convention Architecture Notice */}
      <div style={{
        backgroundColor: '#0c4a6e',
        border: '1px solid #0284c7',
        borderRadius: '12px',
        padding: '16px 20px',
        marginBottom: '28px',
        fontSize: '0.88rem',
        color: '#e0f2fe',
        display: 'flex',
        alignItems: 'center',
        gap: '12px'
      }}>
        <span style={{ fontSize: '1.5rem' }}>💡</span>
        <div>
          <strong>SOA Date Range Convention:</strong> Check-in date is <em>inclusive</em> and Check-out date is <em>exclusive</em> (occupied night count). A booking ending on Oct 15 frees the room for another guest checking in on Oct 15.
        </div>
      </div>

      {/* Search Form Card */}
      <div style={{
        backgroundColor: '#1e293b',
        border: '1px solid #334155',
        borderRadius: '16px',
        padding: '28px',
        marginBottom: '40px',
        boxShadow: '0 10px 25px rgba(0,0,0,0.3)'
      }}>
        <form onSubmit={handleSearch} style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '20px', alignItems: 'end' }}>
          <div>
            <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '8px' }}>
              Resort / Property
            </label>
            <select
              value={propertyId}
              onChange={(e) => setPropertyId(e.target.value)}
              style={{
                width: '100%',
                padding: '11px 14px',
                borderRadius: '8px',
                border: '1px solid #475569',
                backgroundColor: '#0f172a',
                color: '#f8fafc',
                fontSize: '0.95rem'
              }}
            >
              {properties.map((p) => (
                <option key={p.id} value={p.id}>{p.name} ({p.city})</option>
              ))}
            </select>
          </div>

          <div>
            <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '8px' }}>
              Check-In Date (Arrival)
            </label>
            <input
              type="date"
              required
              min={new Date().toISOString().split('T')[0]}
              value={checkInDate}
              onChange={(e) => setCheckInDate(e.target.value)}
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
            <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '8px' }}>
              Check-Out Date (Departure)
            </label>
            <input
              type="date"
              required
              min={checkInDate || new Date().toISOString().split('T')[0]}
              value={checkOutDate}
              onChange={(e) => setCheckOutDate(e.target.value)}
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

          <button
            type="submit"
            disabled={loading}
            style={{
              backgroundColor: '#f59e0b',
              color: '#0f172a',
              padding: '12px 24px',
              borderRadius: '8px',
              border: 'none',
              fontSize: '1rem',
              fontWeight: 700,
              cursor: loading ? 'not-allowed' : 'pointer',
              height: '45px',
              boxShadow: '0 4px 12px rgba(245, 158, 11, 0.3)'
            }}
          >
            {loading ? 'Calculating...' : '🔍 Search Availability'}
          </button>
        </form>
      </div>

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />

      {/* Results Section */}
      {loading ? (
        <div style={{ textAlign: 'center', padding: '60px', color: '#94a3b8' }}>
          Interrogating Booking Service &amp; Room Service via API Gateway...
        </div>
      ) : searched && availableRooms.length === 0 ? (
        <div style={{
          textAlign: 'center',
          padding: '60px 20px',
          backgroundColor: '#1e293b',
          borderRadius: '16px',
          border: '1px solid #334155'
        }}>
          <span style={{ fontSize: '3rem', display: 'block', marginBottom: '16px' }}>🏨</span>
          <h3 style={{ color: '#f8fafc', fontSize: '1.4rem', marginBottom: '8px' }}>No Rooms Available for These Dates</h3>
          <p style={{ color: '#94a3b8', maxWidth: '500px', margin: '0 auto 20px', lineHeight: '1.6' }}>
            All rooms in this resort are already reserved for {checkInDate} to {checkOutDate}. Please select another date range or try our other luxury resort!
          </p>
        </div>
      ) : (
        <div>
          {searched && (
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px' }}>
              <h2 style={{ fontSize: '1.4rem', color: '#f8fafc', fontWeight: 700 }}>
                {availableRooms.length} Available Room{availableRooms.length > 1 ? 's' : ''} Found
              </h2>
              <span style={{ color: '#94a3b8', fontSize: '0.9rem' }}>
                Stay Duration: <strong>{availableRooms[0]?.totalNights || 1} Night(s)</strong>
              </span>
            </div>
          )}

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: '24px' }}>
            {availableRooms.map((room) => (
              <div
                key={room.roomId}
                style={{
                  backgroundColor: '#1e293b',
                  border: '1px solid #334155',
                  borderRadius: '16px',
                  padding: '24px',
                  display: 'flex',
                  flexDirection: 'column',
                  boxShadow: '0 8px 16px rgba(0,0,0,0.25)',
                  position: 'relative'
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '10px' }}>
                  <div>
                    <span style={{
                      backgroundColor: '#064e3b',
                      color: '#6ee7b7',
                      padding: '3px 8px',
                      borderRadius: '6px',
                      fontSize: '0.75rem',
                      fontWeight: 700
                    }}>
                      Room {room.roomNumber} (Floor {room.floor})
                    </span>
                    <h3 style={{ color: '#f8fafc', fontSize: '1.3rem', fontWeight: 700, marginTop: '6px' }}>
                      {room.roomTypeName}
                    </h3>
                  </div>
                  <div style={{ textAlign: 'right' }}>
                    <div style={{ color: '#f59e0b', fontSize: '1.4rem', fontWeight: 800 }}>
                      ${room.totalPrice}
                    </div>
                    <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>
                      ${room.basePricePerNight}/night • {room.totalNights} night(s)
                    </div>
                  </div>
                </div>

                <p style={{ color: '#94a3b8', fontSize: '0.88rem', lineHeight: '1.5', marginBottom: '18px', flex: 1 }}>
                  {room.description}
                </p>

                <div style={{ borderTop: '1px solid #334155', paddingTop: '16px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <div style={{ fontSize: '0.8rem', color: '#64748b' }}>
                    👥 Up to {room.capacityAdults} Adults, {room.capacityChildren} Children
                  </div>
                  <button
                    onClick={() => handleBookNow(room)}
                    style={{
                      backgroundColor: '#2563eb',
                      color: '#fff',
                      border: 'none',
                      padding: '10px 18px',
                      borderRadius: '8px',
                      fontSize: '0.9rem',
                      fontWeight: 600,
                      cursor: 'pointer'
                    }}
                  >
                    Reserve Room →
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
