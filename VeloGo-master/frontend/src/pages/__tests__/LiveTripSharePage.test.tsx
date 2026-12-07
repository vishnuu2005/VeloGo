import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import { LiveTripSharePage } from '../LiveTripSharePage';
import { tripShareApi } from '../../services/tripShareApi';

vi.mock('../../services/tripShareApi', () => ({
  tripShareApi: {
    createShareToken: vi.fn(),
    getSharedTrip: vi.fn(),
  },
}));

describe('LiveTripSharePage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders live trip status for a valid token', async () => {
    vi.mocked(tripShareApi.getSharedTrip).mockResolvedValue({
      rideId: 'ride-1',
      pickupAddress: 'Indiranagar Metro',
      destAddress: 'Kempegowda Airport',
      status: 'IN_PROGRESS',
      etaMinutes: 28,
      vehicleCategory: 'CAB',
      expiresAt: '2026-12-08T12:00:00',
    });

    render(
      <MemoryRouter initialEntries={['/track/valid-token']}>
        <Routes>
          <Route path="/track/:token" element={<LiveTripSharePage />} />
        </Routes>
      </MemoryRouter>
    );

    expect(await screen.findByText('Indiranagar Metro')).toBeInTheDocument();
    expect(screen.getByText('IN_PROGRESS')).toBeInTheDocument();
    expect(screen.getByText('28 mins')).toBeInTheDocument();
  });

  it('renders expired fallback when token fails', async () => {
    vi.mocked(tripShareApi.getSharedTrip).mockRejectedValue(
      new Error('This trip share link has expired or is no longer active.')
    );

    render(
      <MemoryRouter initialEntries={['/track/expired-token']}>
        <Routes>
          <Route path="/track/:token" element={<LiveTripSharePage />} />
        </Routes>
      </MemoryRouter>
    );

    expect(await screen.findByText(/Link Unavailable or Expired/i)).toBeInTheDocument();
  });
});

