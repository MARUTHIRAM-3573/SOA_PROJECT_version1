import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { BookingPage } from '../pages/BookingPage';
import { AuthProvider } from '../context/AuthContext';

describe('Booking Page Validation and Error States', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('displays warning when booking parameters are missing from URL', () => {
    render(
      <MemoryRouter initialEntries={['/booking']}>
        <AuthProvider>
          <BookingPage />
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText(/Incomplete booking parameters/i)).toBeInTheDocument();
  });
});
