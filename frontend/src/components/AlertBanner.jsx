import React from 'react';

export function AlertBanner({ type = 'error', message, onClose }) {
  if (!message) return null;

  const styles = {
    error: { bg: '#450a0a', border: '#b91c1c', text: '#fca5a5', icon: '⚠️' },
    conflict: { bg: '#451a03', border: '#d97706', text: '#fcd34d', icon: '🚫' },
    success: { bg: '#052e16', border: '#16a34a', text: '#86efac', icon: '✅' },
    info: { bg: '#082f49', border: '#0284c7', text: '#7dd3fc', icon: 'ℹ️' },
  };

  const style = styles[type] || styles.error;

  return (
    <div style={{
      backgroundColor: style.bg,
      border: `1px solid ${style.border}`,
      color: style.text,
      padding: '12px 16px',
      borderRadius: '8px',
      marginBottom: '20px',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: '12px',
      fontSize: '0.9rem',
      lineHeight: '1.4'
    }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
        <span style={{ fontSize: '1.1rem' }}>{style.icon}</span>
        <span>{message}</span>
      </div>
      {onClose && (
        <button
          onClick={onClose}
          style={{
            background: 'none',
            border: 'none',
            color: style.text,
            cursor: 'pointer',
            fontSize: '1rem',
            padding: '2px 6px'
          }}
        >
          ✕
        </button>
      )}
    </div>
  );
}
