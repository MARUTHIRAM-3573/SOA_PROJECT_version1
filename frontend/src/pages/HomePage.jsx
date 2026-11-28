import React from 'react';
import { Link } from 'react-router-dom';

export function HomePage() {
  return (
    <div style={{ maxWidth: '1200px', margin: '0 auto', padding: '40px 20px' }}>
      {/* Hero Banner */}
      <div style={{
        background: 'linear-gradient(135deg, #1e3a8a 0%, #0f172a 100%)',
        border: '1px solid #1e40af',
        borderRadius: '20px',
        padding: '60px 40px',
        textAlign: 'center',
        marginBottom: '50px',
        boxShadow: '0 20px 30px -10px rgba(0,0,0,0.6)'
      }}>
        <div style={{ display: 'inline-block', backgroundColor: 'rgba(56, 189, 248, 0.15)', color: '#38bdf8', padding: '6px 16px', borderRadius: '999px', fontSize: '0.85rem', fontWeight: 600, marginBottom: '18px', border: '1px solid rgba(56, 189, 248, 0.3)' }}>
          Distributed Microservices Platform • SOA S004 / PS004
        </div>
        <h1 style={{ fontSize: '3rem', fontWeight: 800, color: '#f8fafc', marginBottom: '16px', letterSpacing: '-1px', lineHeight: '1.2' }}>
          Luxury Resort Living Across Diverse Destinations
        </h1>
        <p style={{ fontSize: '1.2rem', color: '#94a3b8', maxWidth: '750px', margin: '0 auto 32px', lineHeight: '1.6' }}>
          Experience the pinnacle of hospitality with Starlight Stays &amp; Resorts. Real-time availability calculation, guaranteed double-booking prevention, and instant reservation confirmation.
        </p>
        <div style={{ display: 'flex', gap: '16px', justifyContent: 'center', flexWrap: 'wrap' }}>
          <Link to="/availability" style={{
            backgroundColor: '#f59e0b',
            color: '#0f172a',
            padding: '14px 28px',
            borderRadius: '10px',
            textDecoration: 'none',
            fontWeight: 700,
            fontSize: '1rem',
            boxShadow: '0 4px 14px rgba(245, 158, 11, 0.4)'
          }}>
            📅 Check Live Room Availability
          </Link>
          <Link to="/properties" style={{
            backgroundColor: 'transparent',
            color: '#f8fafc',
            border: '1px solid #64748b',
            padding: '14px 28px',
            borderRadius: '10px',
            textDecoration: 'none',
            fontWeight: 600,
            fontSize: '1rem'
          }}>
            Explore Resorts &amp; Villas
          </Link>
        </div>
      </div>

      {/* 3 Core Architecture Pillars */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: '24px', marginBottom: '60px' }}>
        <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '14px', padding: '28px' }}>
          <div style={{ fontSize: '2rem', marginBottom: '12px' }}>🔒</div>
          <h3 style={{ color: '#f8fafc', fontSize: '1.25rem', marginBottom: '10px' }}>Zero Double-Bookings</h3>
          <p style={{ color: '#94a3b8', fontSize: '0.92rem', lineHeight: '1.6' }}>
            Our Booking Service uses strict date-window overlap detection with ACID transactional isolation. An inclusive check-in and exclusive check-out algorithm guarantees no two reservations collide.
          </p>
        </div>

        <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '14px', padding: '28px' }}>
          <div style={{ fontSize: '2rem', marginBottom: '12px' }}>⚡</div>
          <h3 style={{ color: '#f8fafc', fontSize: '1.25rem', marginBottom: '10px' }}>Dynamic Real-Time Availability</h3>
          <p style={{ color: '#94a3b8', fontSize: '0.92rem', lineHeight: '1.6' }}>
            Availability is calculated dynamically from physical room status and active bookings, rather than a static boolean flag. Cancellations immediately release inventory back to the market.
          </p>
        </div>

        <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '14px', padding: '28px' }}>
          <div style={{ fontSize: '2rem', marginBottom: '12px' }}>🌐</div>
          <h3 style={{ color: '#f8fafc', fontSize: '1.25rem', marginBottom: '10px' }}>Clean SOA &amp; API Gateway</h3>
          <p style={{ color: '#94a3b8', fontSize: '0.92rem', lineHeight: '1.6' }}>
            The React frontend communicates exclusively through the Spring Cloud API Gateway (port 8080), which dynamically routes calls to Eureka-registered microservices with full CORS and JWT security.
          </p>
        </div>
      </div>

      {/* Featured Destinations */}
      <div style={{ marginBottom: '50px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '24px' }}>
          <div>
            <h2 style={{ fontSize: '1.8rem', color: '#f8fafc', fontWeight: 700 }}>Featured Starlight Properties</h2>
            <p style={{ color: '#94a3b8', fontSize: '0.95rem' }}>Select a destination to check rooms and current rates</p>
          </div>
          <Link to="/properties" style={{ color: '#38bdf8', textDecoration: 'none', fontWeight: 600 }}>View all resorts →</Link>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: '24px' }}>
          {/* Card 1 */}
          <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '14px', overflow: 'hidden' }}>
            <div style={{ height: '160px', backgroundColor: '#0284c7', padding: '24px', display: 'flex', flexDirection: 'column', justifyContent: 'flex-end', background: 'linear-gradient(to top, rgba(15,23,42,0.9), rgba(2,132,199,0.5))' }}>
              <span style={{ fontSize: '0.8rem', color: '#38bdf8', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '1px' }}>Tropical Sanctuary</span>
              <h3 style={{ color: '#fff', fontSize: '1.4rem', fontWeight: 700 }}>Starlight Ocean Resort &amp; Spa</h3>
            </div>
            <div style={{ padding: '20px' }}>
              <p style={{ color: '#94a3b8', fontSize: '0.9rem', marginBottom: '16px', lineHeight: '1.5' }}>
                Wailea, Maui, Hawaii • 5-Star Beachfront Overwater Bungalows &amp; Private Cabanas.
              </p>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span style={{ color: '#f8fafc', fontWeight: 700 }}>From $350 / night</span>
                <Link to="/availability?propertyId=1" style={{ backgroundColor: '#2563eb', color: '#fff', padding: '8px 16px', borderRadius: '6px', textDecoration: 'none', fontSize: '0.85rem', fontWeight: 600 }}>Book Maui</Link>
              </div>
            </div>
          </div>

          {/* Card 2 */}
          <div style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '14px', overflow: 'hidden' }}>
            <div style={{ height: '160px', backgroundColor: '#7c3aed', padding: '24px', display: 'flex', flexDirection: 'column', justifyContent: 'flex-end', background: 'linear-gradient(to top, rgba(15,23,42,0.9), rgba(124,58,237,0.5))' }}>
              <span style={{ fontSize: '0.8rem', color: '#c084fc', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '1px' }}>Mountain Escape</span>
              <h3 style={{ color: '#fff', fontSize: '1.4rem', fontWeight: 700 }}>Starlight Alpine Mountain Lodge</h3>
            </div>
            <div style={{ padding: '20px' }}>
              <p style={{ color: '#94a3b8', fontSize: '0.9rem', marginBottom: '16px', lineHeight: '1.5' }}>
                Highland Peak, Aspen, Colorado • Ski-in/Ski-out Chalets with Heated Radiant Pools.
              </p>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span style={{ color: '#f8fafc', fontWeight: 700 }}>From $280 / night</span>
                <Link to="/availability?propertyId=2" style={{ backgroundColor: '#2563eb', color: '#fff', padding: '8px 16px', borderRadius: '6px', textDecoration: 'none', fontSize: '0.85rem', fontWeight: 600 }}>Book Aspen</Link>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
