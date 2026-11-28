import React, { useState, useEffect } from 'react';
import { api } from '../services/api';
import { AlertBanner } from '../components/AlertBanner';

export function AdminRoomsPage() {
  const [rooms, setRooms] = useState([]);
  const [properties, setProperties] = useState([]);
  const [roomTypes, setRoomTypes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState(null);

  const [showAddForm, setShowAddForm] = useState(false);
  const [newRoom, setNewRoom] = useState({
    propertyId: '',
    roomTypeId: '',
    roomNumber: '',
    floor: 1,
    status: 'ACTIVE',
  });

  useEffect(() => {
    loadAllData();
  }, []);

  const loadAllData = async () => {
    try {
      setLoading(true);
      const [rData, pData, rtData] = await Promise.all([
        api.rooms.getAll(),
        api.properties.getAll(),
        api.roomTypes.getAll(),
      ]);
      setRooms(rData);
      setProperties(pData);
      setRoomTypes(rtData);
      if (pData.length > 0 && !newRoom.propertyId) {
        setNewRoom((prev) => ({ ...prev, propertyId: pData[0].id }));
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleStatusChange = async (roomId, newStatus) => {
    setError(null);
    setSuccess(null);
    try {
      await api.rooms.updateStatus(roomId, newStatus);
      setSuccess(`Room #${roomId} status successfully transitioned to ${newStatus}.`);
      setRooms((prev) =>
        prev.map((r) => (r.id === roomId ? { ...r, status: newStatus } : r))
      );
    } catch (err) {
      setError(err.message || 'Failed to update room status');
    }
  };

  const handleCreateRoom = async (e) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);

    try {
      const payload = {
        propertyId: Number(newRoom.propertyId),
        roomTypeId: Number(newRoom.roomTypeId),
        roomNumber: newRoom.roomNumber,
        floor: Number(newRoom.floor),
        status: newRoom.status,
      };

      const created = await api.rooms.create(payload);
      setSuccess(`Room ${created.roomNumber} created and added to physical inventory!`);
      setShowAddForm(false);
      setNewRoom({
        propertyId: properties[0]?.id || '',
        roomTypeId: '',
        roomNumber: '',
        floor: 1,
        status: 'ACTIVE',
      });
      loadAllData();
    } catch (err) {
      setError(err.message);
    }
  };

  const filteredRoomTypes = newRoom.propertyId
    ? roomTypes.filter((rt) => String(rt.propertyId) === String(newRoom.propertyId))
    : roomTypes;

  return (
    <div style={{ maxWidth: '1100px', margin: '0 auto', padding: '40px 20px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '24px' }}>
        <div>
          <span style={{ fontSize: '0.8rem', color: '#c084fc', textTransform: 'uppercase', fontWeight: 700, letterSpacing: '1px' }}>
            Staff &amp; Admin Operations
          </span>
          <h1 style={{ fontSize: '2.2rem', color: '#f8fafc', fontWeight: 800, marginTop: '4px' }}>
            Physical Room Inventory &amp; Status Controls
          </h1>
        </div>
        <button
          onClick={() => setShowAddForm(!showAddForm)}
          style={{
            backgroundColor: showAddForm ? '#475569' : '#7c3aed',
            color: '#fff',
            border: 'none',
            padding: '10px 20px',
            borderRadius: '8px',
            fontWeight: 600,
            cursor: 'pointer'
          }}
        >
          {showAddForm ? '✕ Close Form' : '+ Add Physical Room'}
        </button>
      </div>

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />
      <AlertBanner type="success" message={success} onClose={() => setSuccess(null)} />

      {/* Add Room Modal/Drawer */}
      {showAddForm && (
        <div style={{
          backgroundColor: '#1e293b',
          border: '1px solid #7c3aed',
          borderRadius: '16px',
          padding: '28px',
          marginBottom: '32px',
          boxShadow: '0 10px 30px rgba(0,0,0,0.4)'
        }}>
          <h3 style={{ color: '#c084fc', fontSize: '1.2rem', fontWeight: 700, marginBottom: '20px' }}>
            Register Physical Room Unit
          </h3>

          <form onSubmit={handleCreateRoom} style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '16px' }}>
            <div>
              <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Property *</label>
              <select
                required
                value={newRoom.propertyId}
                onChange={(e) => setNewRoom({ ...newRoom, propertyId: e.target.value, roomTypeId: '' })}
                style={{ width: '100%', padding: '9px 12px', borderRadius: '6px', border: '1px solid #475569', backgroundColor: '#0f172a', color: '#f8fafc' }}
              >
                {properties.map((p) => (
                  <option key={p.id} value={p.id}>{p.name}</option>
                ))}
              </select>
            </div>

            <div>
              <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Room Type / Category *</label>
              <select
                required
                value={newRoom.roomTypeId}
                onChange={(e) => setNewRoom({ ...newRoom, roomTypeId: e.target.value })}
                style={{ width: '100%', padding: '9px 12px', borderRadius: '6px', border: '1px solid #475569', backgroundColor: '#0f172a', color: '#f8fafc' }}
              >
                <option value="">Select Room Type</option>
                {filteredRoomTypes.map((rt) => (
                  <option key={rt.id} value={rt.id}>{rt.name} (${rt.basePrice}/night)</option>
                ))}
              </select>
            </div>

            <div>
              <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Room Number *</label>
              <input
                type="text"
                required
                value={newRoom.roomNumber}
                onChange={(e) => setNewRoom({ ...newRoom, roomNumber: e.target.value })}
                placeholder="e.g. 305"
                style={{ width: '100%', padding: '9px 12px', borderRadius: '6px', border: '1px solid #475569', backgroundColor: '#0f172a', color: '#f8fafc' }}
              />
            </div>

            <div>
              <label style={{ display: 'block', color: '#cbd5e1', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Floor</label>
              <input
                type="number"
                min={0}
                value={newRoom.floor}
                onChange={(e) => setNewRoom({ ...newRoom, floor: e.target.value })}
                style={{ width: '100%', padding: '9px 12px', borderRadius: '6px', border: '1px solid #475569', backgroundColor: '#0f172a', color: '#f8fafc' }}
              />
            </div>

            <div style={{ gridColumn: 'span 2', display: 'flex', justifyContent: 'flex-end', gap: '12px', marginTop: '8px' }}>
              <button
                type="button"
                onClick={() => setShowAddForm(false)}
                style={{ padding: '9px 18px', backgroundColor: '#334155', color: '#f8fafc', border: 'none', borderRadius: '6px', cursor: 'pointer' }}
              >
                Cancel
              </button>
              <button
                type="submit"
                style={{ padding: '9px 22px', backgroundColor: '#7c3aed', color: '#fff', border: 'none', borderRadius: '6px', fontWeight: 600, cursor: 'pointer' }}
              >
                Save Room
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Rooms Table with Live Status Controls */}
      <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '12px', overflowX: 'auto' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: '0.9rem' }}>
          <thead>
            <tr style={{ backgroundColor: '#0f172a', borderBottom: '1px solid #334155', color: '#94a3b8' }}>
              <th style={{ padding: '14px 18px' }}>Room #</th>
              <th style={{ padding: '14px 18px' }}>Resort Property</th>
              <th style={{ padding: '14px 18px' }}>Category</th>
              <th style={{ padding: '14px 18px' }}>Floor</th>
              <th style={{ padding: '14px 18px' }}>Current Operational Status</th>
              <th style={{ padding: '14px 18px', textAlign: 'right' }}>Update Operational State</th>
            </tr>
          </thead>
          <tbody>
            {rooms.map((r) => (
              <tr key={r.id} style={{ borderBottom: '1px solid #334155' }}>
                <td style={{ padding: '14px 18px', color: '#f8fafc', fontWeight: 700 }}>{r.roomNumber}</td>
                <td style={{ padding: '14px 18px', color: '#cbd5e1' }}>{r.propertyName || `Property #${r.propertyId}`}</td>
                <td style={{ padding: '14px 18px', color: '#38bdf8' }}>{r.roomTypeName}</td>
                <td style={{ padding: '14px 18px', color: '#94a3b8' }}>Floor {r.floor}</td>
                <td style={{ padding: '14px 18px' }}>
                  <span style={{
                    padding: '3px 8px',
                    borderRadius: '999px',
                    fontSize: '0.72rem',
                    fontWeight: 700,
                    backgroundColor: r.status === 'ACTIVE' ? '#064e3b' : r.status === 'MAINTENANCE' ? '#78350f' : '#450a0a',
                    color: r.status === 'ACTIVE' ? '#6ee7b7' : r.status === 'MAINTENANCE' ? '#fcd34d' : '#fca5a5'
                  }}>
                    {r.status}
                  </span>
                </td>
                <td style={{ padding: '14px 18px', textAlign: 'right' }}>
                  <select
                    value={r.status}
                    onChange={(e) => handleStatusChange(r.id, e.target.value)}
                    style={{
                      padding: '5px 10px',
                      borderRadius: '6px',
                      border: '1px solid #475569',
                      backgroundColor: '#0f172a',
                      color: '#f8fafc',
                      fontSize: '0.8rem',
                      fontWeight: 600,
                      cursor: 'pointer'
                    }}
                  >
                    <option value="ACTIVE">ACTIVE (Bookable)</option>
                    <option value="MAINTENANCE">MAINTENANCE (Blocked)</option>
                    <option value="INACTIVE">INACTIVE (Hidden)</option>
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
