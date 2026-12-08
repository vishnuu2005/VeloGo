import { describe, it, expect, vi, beforeEach } from 'vitest';
import '@testing-library/jest-dom/vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { ReceiptModal } from '../ReceiptModal';
import { api } from '../../services/api';

vi.mock('../../services/api', () => ({
  api: {
    payments: {
      getReceipt: vi.fn(),
    },
  },
}));

describe('ReceiptModal', () => {
  const mockReceipt = {
    paymentId: 'pay-1234567890ab',
    rideId: 'ride-1',
    date: '2026-12-08',
    customerName: 'Asha',
    customerPhone: '9876543210',
    captainName: 'Ravi',
    vehicleModel: 'Honda Activa',
    registrationNumber: 'KA01AB1234',
    pickupAddress: 'Indiranagar',
    destAddress: 'MG Road',
    distanceKm: 4.5,
    durationMinutes: 14,
    baseFare: 25,
    distanceCharge: 40.5,
    timeCharge: 21,
    bookingFee: 5,
    discountAmount: 10,
    taxAmount: 4.08,
    totalAmount: 85.58,
    method: 'RAZORPAY' as const,
    transactionRef: 'txn_abcdef123456',
  };

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders itemized receipt details inside an accessible dialog and closes on Escape', async () => {
    vi.mocked(api.payments.getReceipt).mockResolvedValue(mockReceipt as never);
    const onClose = vi.fn();

    render(<ReceiptModal rideId="ride-1" onClose={onClose} />);

    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(await screen.findByText('TAX INVOICE')).toBeInTheDocument();
    expect(screen.getByText('₹85.58')).toBeInTheDocument();
    expect(screen.getByText('-₹10.00')).toBeInTheDocument();

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('shows error state when receipt fetch fails', async () => {
    vi.mocked(api.payments.getReceipt).mockRejectedValue(new Error('Network error'));
    const onClose = vi.fn();

    render(<ReceiptModal rideId="ride-missing" onClose={onClose} />);

    await waitFor(() => {
      expect(screen.getByText('Failed to load receipt details.')).toBeInTheDocument();
    });
  });
});
