import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../services/api';
import { AlertBanner } from '../components/AlertBanner';

export function RoomsPage() {
  const [properties, setProperties] = useState([]);
  const [roomTypes, setRoomTypes] = useState([]);
  const [rooms, setRooms] = useState([]);
  const [selectedProperty, setSelectedProperty] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    loadData();
  }, []);

  const loadData = async () => {
    try {
      setLoading(true);
      const [propsData, rTypesData, roomsData] = await Promise.all([
        api.properties.getAll(true),
        api.roomTypes.getAll(),
        api.rooms.getAll(),
      ]);
      setProperties(propsData);
      setRoomTypes(rTypesData);
      setRooms(roomsData);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const filteredRooms = selectedProperty
    ? rooms.filter((r) => String(r.propertyId) === String(selectedProperty))
    : rooms;

  return (
    <div style={{ maxWidth: '1200px', margin: '0 auto', padding: '40px 20px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '16px', marginBottom: '30px' }}>
        <div>
          <h1 style={{ fontSize: '2.2rem', color: '#f8fafc', fontWeight: 800, marginBottom: '6px' }}>
            Room Catalog &amp; Physical Inventory
          </h1>
          <p style={{ color: '#94a3b8' }}>
            View physical rooms, suite configurations, floor locations, and current operational statuses
          </p>
        </div>

        {/* Filter dropdown */}
        <select
          value={selectedProperty}
          onChange={(e) => setSelectedProperty(e.target.value)}
          style={{
            padding: '10px 16px',
            borderRadius: '8px',
            border: '1px solid #475569',
            backgroundColor: '#1e293b',
            color: '#f8fafc',
            fontSize: '0.95rem'
          }}
        >
          <option value="">All Properties (Combined)</option>
          {properties.map((p) => (
            <option key={p.id} value={p.id}>{p.name}</option>
          ))}
        </select>
      </div>

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />

      {/* Room Types Showcase */}
      <div style={{ marginBottom: '40px' }}>
        <h2 style={{ fontSize: '1.4rem', color: '#38bdf8', marginBottom: '16px', fontWeight: 700 }}>
          Room Categories &amp; Base Rates
        </h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '20px' }}>
          {roomTypes.map((rt) => (
            <div key={rt.id} style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '12px', padding: '20px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '8px' }}>
                <h4 style={{ color: '#f8fafc', fontSize: '1.1rem', fontWeight: 700 }}>{rt.name}</h4>
                <span style={{ color: '#f59e0b', fontWeight: 800, fontSize: '1.1rem' }}>${rt.basePrice}</span>
              </div>
              <p style={{ color: '#94a3b8', fontSize: '0.85rem', lineHeight: '1.5', marginBottom: '12px' }}>
                {rt.description}
              </p>
              <div style={{ fontSize: '0.8rem', color: '#64748b' }}>
                👥 Capacity: {rt.capacityAdults} Adults, {rt.capacityChildren} Children
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Physical Rooms Table */}
      <div>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
          <h2 style={{ fontSize: '1.4rem', color: '#f8fafc', fontWeight: 700 }}>
            Physical Rooms ({filteredRooms.length} Units)
          </h2>
          <Link to="/availability" style={{ color: '#f59e0b', textDecoration: 'none', fontWeight: 600, fontSize: '0.9rem' }}>
            Check Date Availability →
          </Link>
        </div>

        {loading ? (
          <div style={{ textAlign: 'center', padding: '40px', color: '#94a3b8' }}>Loading physical inventory...</div>
        ) : (
          <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '12px', overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: '0.9rem' }}>
              <thead>
                <tr style={{ backgroundColor: '#0f172a', borderBottom: '1px solid #334155', color: '#94a3b8' }}>
                  <th style={{ padding: '14px 18px' }}>Room #</th>
                  <th style={{ padding: '14px 18px' }}>Property</th>
                  <th style={{ padding: '14px 18px' }}>Category</th>
                  <th style={{ padding: '14px 18px' }}>Floor</th>
                  <th style={{ padding: '14px 18px' }}>Operational Status</th>
                  <th style={{ padding: '14px 18px', textAlign: 'right' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {filteredRooms.map((room) => (
                  <tr key={room.id} style={{ borderBottom: '1px solid #334155' }}>
                    <td style={{ padding: '14px 18px', color: '#f8fafc', fontWeight: 700 }}>{room.roomNumber}</td>
                    <td style={{ padding: '14px 18px', color: '#cbd5e1' }}>{room.propertyName || `Property #${room.propertyId}`}</td>
                    <td style={{ padding: '14px 18px', color: '#38bdf8' }}>{room.roomTypeName || `Type #${room.roomTypeId}`}</td>
                    <td style={{ padding: '14px 18px', color: '#94a3b8' }}>Floor {room.floor}</td>
                    <td style={{ padding: '14px 18px' }}>
                      <span style={{
                        padding: '4px 10px',
                        borderRadius: '999px',
                        fontSize: '0.75rem',
                        fontWeight: 700,
                        backgroundColor: room.status === 'ACTIVE' ? '#064e3b' : room.status === 'MAINTENANCE' ? '#78350f' : '#450a0a',
                        color: room.status === 'ACTIVE' ? '#6ee7b7' : room.status === 'MAINTENANCE' ? '#fcd34d' : '#fca5a5'
                      }}>
                        {room.status}
                      </span>
                    </td>
                    <td style={{ padding: '14px 18px', textAlign: 'right' }}>
                      <Link
                        to={`/availability?propertyId=${room.propertyId}`}
                        style={{
                          backgroundColor: '#2563eb',
                          color: '#fff',
                          padding: '6px 12px',
                          borderRadius: '6px',
                          textDecoration: 'none',
                          fontSize: '0.8rem',
                          fontWeight: 600
                        }}
                      >
                        Check Dates
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
