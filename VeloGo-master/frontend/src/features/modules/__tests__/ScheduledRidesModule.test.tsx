import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import { ScheduledRidesModule } from '../ScheduledRidesModule';
import { scheduledRidesApi } from '../../../services/scheduledRidesApi';

vi.mock('../../../services/scheduledRidesApi', () => ({
  scheduledRidesApi: {
    getByUserId: vi.fn(),
    create: vi.fn(),
    cancel: vi.fn(),
    delete: vi.fn(),
  },
}));

describe('ScheduledRidesModule', () => {
  const onNotice = vi.fn();

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('loads and displays scheduled rides from API', async () => {
    vi.mocked(scheduledRidesApi.getByUserId).mockResolvedValue([
      {
        id: 'sr-1',
        userId: 'u-cust-001',
        pickupLocation: 'Indiranagar',
        dropLocation: 'Airport',
        scheduledTime: '2026-12-20T10:00:00',
        status: 'SCHEDULED',
        createdAt: '2026-12-07T10:00:00',
      },
    ]);

    render(<ScheduledRidesModule userId="u-cust-001" onNotice={onNotice} />);

    expect(await screen.findByText(/Indiranagar/i)).toBeInTheDocument();
    expect(screen.getByText(/Airport/i)).toBeInTheDocument();
  });

  it('shows conflict error banner when API rejects overlapping slot', async () => {
    vi.mocked(scheduledRidesApi.getByUserId).mockResolvedValue([]);
    vi.mocked(scheduledRidesApi.create).mockRejectedValue(
      new Error('User already has a scheduled ride within 30 minutes of this time slot.')
    );

    render(<ScheduledRidesModule userId="u-cust-001" onNotice={onNotice} />);
    await screen.findByText(/No scheduled rides yet/i);

    fireEvent.click(screen.getByRole('button', { name: /\+ Schedule a ride/i }));
    fireEvent.change(screen.getByPlaceholderText(/Indiranagar Metro/i), { target: { value: 'MG Road' } });
    fireEvent.change(screen.getByPlaceholderText(/Kempegowda Airport/i), { target: { value: 'Whitefield' } });
    fireEvent.click(screen.getByRole('button', { name: /Save plan/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/within 30 minutes/i);
    });
  });
});

