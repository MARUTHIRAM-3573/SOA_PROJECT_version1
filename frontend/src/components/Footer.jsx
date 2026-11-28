import React from 'react';

export function Footer() {
  return (
    <footer style={{
      backgroundColor: '#0a0f1d',
      borderTop: '1px solid #1e293b',
      padding: '2.5rem 2rem 1.5rem',
      marginTop: 'auto',
      color: '#94a3b8',
      fontSize: '0.9rem'
    }}>
      <div style={{ maxWidth: '1200px', margin: '0 auto', display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))', gap: '2rem', marginBottom: '2rem' }}>
        <div>
          <h4 style={{ color: '#f8fafc', fontSize: '1.1rem', marginBottom: '0.8rem' }}>✨ Starlight Stays &amp; Resorts</h4>
          <p style={{ lineHeight: '1.5', fontSize: '0.85rem' }}>
            Multi-Property Hospitality Reservation &amp; Management Platform. Built under university-level Service-Oriented Architecture (SOA) specifications (S004 / PS004).
          </p>
        </div>
        <div>
          <h4 style={{ color: '#f8fafc', fontSize: '1.0rem', marginBottom: '0.8rem' }}>Distributed Microservices Topology</h4>
          <ul style={{ listStyle: 'none', padding: 0, fontSize: '0.85rem', lineHeight: '1.8' }}>
            <li>📡 <strong>Eureka Registry:</strong> Port 8761</li>
            <li>🚪 <strong>API Gateway:</strong> Port 8080 (Primary Frontend Entry)</li>
            <li>👤 <strong>User Service:</strong> Port 8081</li>
            <li>🏨 <strong>Room Service:</strong> Port 8082</li>
            <li>📅 <strong>Booking Service:</strong> Port 8083</li>
          </ul>
        </div>
        <div>
          <h4 style={{ color: '#f8fafc', fontSize: '1.0rem', marginBottom: '0.8rem' }}>Architectural Guarantees</h4>
          <p style={{ fontSize: '0.85rem', lineHeight: '1.5' }}>
            • Physical Database-per-Service (PostgreSQL)<br />
            • Real-time Concurrency &amp; Double-Booking Guard<br />
            • Stateless JWT Authentication &amp; RBAC<br />
            • Dynamic Room Availability Calculation
          </p>
        </div>
      </div>
      <div style={{ textAlign: 'center', paddingTop: '1.5rem', borderTop: '1px solid #1e293b', fontSize: '0.8rem' }}>
        &copy; {new Date().getFullYear()} Starlight Stays &amp; Resorts. All Rights Reserved. Service-Oriented Architecture Capstone.
      </div>
    </footer>
  );
}
