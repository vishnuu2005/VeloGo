import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import { PostTripRatingModal } from '../PostTripRatingModal';
import { reviewsApi } from '../../services/reviewsApi';

vi.mock('../../services/reviewsApi', () => ({
  reviewsApi: {
    submit: vi.fn(),
    getDriverSummary: vi.fn(),
  },
}));

describe('PostTripRatingModal', () => {
  const onClose = vi.fn();
  const onSubmitted = vi.fn();

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('allows selecting star rating, quick tags, and submitting review', async () => {
    vi.mocked(reviewsApi.submit).mockResolvedValue({
      id: 'rev-1',
      rideId: 'ride-1',
      driverId: 'driver-1',
      riderId: 'rider-1',
      rating: 4,
      tags: ['Clean Car'],
      comment: 'Smooth trip',
      createdAt: '2026-12-07T12:00:00',
    });

    render(
      <PostTripRatingModal
        rideId="ride-1"
        driverId="driver-1"
        riderId="rider-1"
        driverName="Rahul"
        onClose={onClose}
        onSubmitted={onSubmitted}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: '4 stars' }));
    fireEvent.click(screen.getByRole('button', { name: 'Clean Car' }));
    fireEvent.change(screen.getByPlaceholderText(/Share details about your trip/i), {
      target: { value: 'Smooth trip' },
    });
    fireEvent.click(screen.getByRole('button', { name: /Submit Review/i }));

    await waitFor(() => {
      expect(reviewsApi.submit).toHaveBeenCalledWith({
        rideId: 'ride-1',
        driverId: 'driver-1',
        riderId: 'rider-1',
        rating: 4,
        tags: ['Clean Car'],
        comment: 'Smooth trip',
      });
      expect(onSubmitted).toHaveBeenCalled();
      expect(onClose).toHaveBeenCalled();
    });
  });
});

