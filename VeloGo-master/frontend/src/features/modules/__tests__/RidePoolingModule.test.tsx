import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import { RidePoolingModule } from '../RidePoolingModule';
import { ridePoolApi } from '../../../services/ridePoolApi';

vi.mock('../../../services/ridePoolApi', () => ({
  ridePoolApi: {
    listOpen: vi.fn(),
    create: vi.fn(),
    join: vi.fn(),
    leave: vi.fn(),
  },
}));

describe('RidePoolingModule', () => {
  const onNotice = vi.fn();

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('lists open pools and allows joining and leaving', async () => {
    vi.mocked(ridePoolApi.listOpen).mockResolvedValue([
      {
        id: 'pool-1',
        originArea: 'Indiranagar',
        destinationArea: 'Whitefield',
        departureTime: '2026-12-20T09:00:00',
        maxSeats: 3,
        availableSeats: 2,
        status: 'OPEN',
      },
    ]);
    vi.mocked(ridePoolApi.join).mockResolvedValue({
      id: 'pool-1',
      originArea: 'Indiranagar',
      destinationArea: 'Whitefield',
      departureTime: '2026-12-20T09:00:00',
      maxSeats: 3,
      availableSeats: 1,
      status: 'OPEN',
    });

    render(<RidePoolingModule userId="u-cust-001" userName="Arun" onNotice={onNotice} />);

    expect(await screen.findByText(/2 \/ 3 seats left/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /^Join$/i }));

    await waitFor(() => {
      expect(ridePoolApi.join).toHaveBeenCalledWith('pool-1');
      expect(screen.getByText(/1 \/ 3 seats left/i)).toBeInTheDocument();
      expect(screen.getByRole('button', { name: /^Leave$/i })).toBeInTheDocument();
    });
  });
});

