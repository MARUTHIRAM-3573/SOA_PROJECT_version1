import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../services/api';
import { AlertBanner } from '../components/AlertBanner';

export function PropertiesPage() {
  const [properties, setProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [searchTerm, setSearchTerm] = useState('');

  useEffect(() => {
    fetchProperties();
  }, []);

  const fetchProperties = async () => {
    try {
      setLoading(true);
      const data = await api.properties.getAll(true);
      setProperties(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const filtered = properties.filter((p) =>
    p.name.toLowerCase().includes(searchTerm.toLowerCase()) ||
    p.city.toLowerCase().includes(searchTerm.toLowerCase()) ||
    p.country.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div style={{ maxWidth: '1200px', margin: '0 auto', padding: '40px 20px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '16px', marginBottom: '32px' }}>
        <div>
          <h1 style={{ fontSize: '2.2rem', color: '#f8fafc', fontWeight: 800, marginBottom: '6px' }}>
            Starlight Resorts &amp; Destinations
          </h1>
          <p style={{ color: '#94a3b8' }}>
            Browse luxury resorts across coastal escapes and mountain retreats
          </p>
        </div>

        {/* Search Input */}
        <input
          type="text"
          placeholder="🔍 Filter by resort name or city..."
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          style={{
            minWidth: '280px',
            padding: '10px 16px',
            borderRadius: '8px',
            border: '1px solid #475569',
            backgroundColor: '#1e293b',
            color: '#f8fafc',
            fontSize: '0.95rem'
          }}
        />
      </div>

      <AlertBanner type="error" message={error} onClose={() => setError(null)} />

      {loading ? (
        <div style={{ textAlign: 'center', padding: '60px', color: '#94a3b8' }}>
          Loading resorts from Room Service via API Gateway...
        </div>
      ) : filtered.length === 0 ? (
        <div style={{ textAlign: 'center', padding: '60px', backgroundColor: '#1e293b', borderRadius: '12px' }}>
          <p style={{ color: '#94a3b8' }}>No properties found matching "{searchTerm}".</p>
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: '28px' }}>
          {filtered.map((property) => (
            <div
              key={property.id}
              style={{
                backgroundColor: '#1e293b',
                border: '1px solid #334155',
                borderRadius: '16px',
                overflow: 'hidden',
                display: 'flex',
                flexDirection: 'column',
                boxShadow: '0 10px 20px rgba(0,0,0,0.3)'
              }}
            >
              <div style={{
                height: '140px',
                background: property.code.includes('OCEAN')
                  ? 'linear-gradient(135deg, #0369a1 0%, #0c4a6e 100%)'
                  : 'linear-gradient(135deg, #6b21a8 0%, #3b0764 100%)',
                padding: '20px',
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between'
              }}>
                <span style={{
                  display: 'inline-block',
                  backgroundColor: 'rgba(0,0,0,0.4)',
                  color: '#38bdf8',
                  padding: '4px 10px',
                  borderRadius: '6px',
                  fontSize: '0.75rem',
                  fontWeight: 700,
                  alignSelf: 'flex-start'
                }}>
                  CODE: {property.code}
                </span>
                <h3 style={{ color: '#fff', fontSize: '1.3rem', fontWeight: 700 }}>
                  {property.name}
                </h3>
              </div>

              <div style={{ padding: '24px', display: 'flex', flexDirection: 'column', flex: 1 }}>
                <div style={{ color: '#38bdf8', fontSize: '0.85rem', fontWeight: 600, marginBottom: '10px' }}>
                  📍 {property.address}, {property.city}, {property.state ? `${property.state}, ` : ''}{property.country}
                </div>

                <p style={{ color: '#94a3b8', fontSize: '0.9rem', lineHeight: '1.6', marginBottom: '20px', flex: 1 }}>
                  {property.description}
                </p>

                <div style={{ borderTop: '1px solid #334155', paddingTop: '16px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <div style={{ fontSize: '0.8rem', color: '#64748b' }}>
                    ✉️ {property.contactEmail || 'desk@starlightstays.com'}
                  </div>
                  <Link
                    to={`/availability?propertyId=${property.id}`}
                    style={{
                      backgroundColor: '#f59e0b',
                      color: '#0f172a',
                      padding: '8px 16px',
                      borderRadius: '8px',
                      textDecoration: 'none',
                      fontWeight: 700,
                      fontSize: '0.85rem'
                    }}
                  >
                    Check Availability
                  </Link>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
