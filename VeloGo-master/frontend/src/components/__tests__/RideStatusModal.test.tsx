import { describe, it, expect, vi, beforeEach } from 'vitest';
import '@testing-library/jest-dom/vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { RideStatusModal } from '../RideStatusModal';
import { Ride } from '../../types';
import { api } from '../../services/api';

vi.mock('canvas-confetti', () => ({
  default: vi.fn(),
}));

vi.mock('../../services/api', () => ({
  api: {
    payments: {
      createOrder: vi.fn(),
      verify: vi.fn(),
    },
    rides: {
      cancel: vi.fn(),
    },
  },
}));

vi.mock('../../services/tripShareApi', () => ({
  tripShareApi: {
    createShareToken: vi.fn(),
  },
}));

describe('RideStatusModal', () => {
  const baseRide: Ride = {
    id: 'ride-12345678',
    customerId: 'cust-1',
    customerName: 'Asha',
    customerPhone: '9876543210',
    vehicleCategory: 'BIKE',
    status: 'COMPLETED',
    pickupAddress: 'MG Road',
    pickupLat: 12.9716,
    pickupLng: 77.5946,
    destAddress: 'Indiranagar',
    destLat: 12.9785,
    destLng: 77.601,
    distanceKm: 4.5,
    durationMinutes: 12,
    estimatedFare: 0,
    finalFare: 0,
    discountAmount: 60,
    taxAmount: 0,
    couponCode: 'FREERIDE',
    otpCode: '1234',
    paymentMethod: 'PROMO_FREE',
    paymentStatus: 'SUCCESS',
    createdAt: '2026-12-08T10:00:00',
  };

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('displays Promo Covered ₹0.00 and skips payment gateway buttons for completed PROMO_FREE rides', () => {
    render(<RideStatusModal ride={baseRide} onRideCancelled={vi.fn()} />);

    expect(screen.getByText('₹0.00')).toBeInTheDocument();
    expect(screen.getByText('Promo Covered')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /View Receipt/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Rate Captain/i })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Pay with Razorpay/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Pay with Cash/i })).not.toBeInTheDocument();
    expect(api.payments.createOrder).not.toHaveBeenCalled();
  });

  it('invokes createOrder and verify for completed positive-fare pending rides', async () => {
    vi.mocked(api.payments.createOrder).mockResolvedValue({
      paymentId: 'pay-1',
      rideId: 'ride-pos-1',
      amount: 60.38,
      currency: 'INR',
      method: 'RAZORPAY',
      status: 'PENDING',
      razorpayOrderId: 'order_123',
      razorpayKeyId: 'rzp_test',
      simulated: true,
    });
    vi.mocked(api.payments.verify).mockResolvedValue({} as never);
    const onPaymentCompleted = vi.fn();

    render(
      <RideStatusModal
        ride={{
          ...baseRide,
          id: 'ride-pos-1',
          estimatedFare: 60.38,
          finalFare: 60.38,
          couponCode: 'VELO50',
          paymentMethod: 'RAZORPAY',
          paymentStatus: 'PENDING',
        }}
        onRideCancelled={vi.fn()}
        onPaymentCompleted={onPaymentCompleted}
      />
    );

    fireEvent.click(screen.getByRole('button', { name: /Pay with Razorpay/i }));

    await waitFor(() => {
      expect(api.payments.createOrder).toHaveBeenCalledWith('ride-pos-1', 'RAZORPAY');
      expect(api.payments.verify).toHaveBeenCalled();
      expect(onPaymentCompleted).toHaveBeenCalledTimes(1);
    });
  });
});
