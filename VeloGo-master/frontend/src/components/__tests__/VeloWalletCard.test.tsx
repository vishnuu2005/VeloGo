import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import { VeloWalletCard } from '../VeloWalletCard';
import { walletApi } from '../../services/walletApi';

vi.mock('../../services/walletApi', () => ({
  walletApi: {
    getBalance: vi.fn(),
    topUp: vi.fn(),
    getTransactions: vi.fn(),
  },
}));

describe('VeloWalletCard', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('displays wallet balance, transactions, and supports quick top-up', async () => {
    vi.mocked(walletApi.getBalance).mockResolvedValue({
      id: 'w-1',
      userId: 'u-cust-001',
      balance: 250,
      updatedAt: '2026-12-07T12:00:00',
    });
    vi.mocked(walletApi.getTransactions).mockResolvedValue([
      {
        id: 'tx-1',
        walletId: 'w-1',
        type: 'CREDIT',
        amount: 250,
        reference: 'Initial top-up',
        createdAt: '2026-12-07T12:00:00',
      },
    ]);
    vi.mocked(walletApi.topUp).mockResolvedValue({
      id: 'w-1',
      userId: 'u-cust-001',
      balance: 350,
      updatedAt: '2026-12-07T12:05:00',
    });

    render(<VeloWalletCard userId="u-cust-001" />);

    expect(await screen.findByText('₹250.00')).toBeInTheDocument();
    expect(screen.getByText('Initial top-up')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /₹100$/i }));

    await waitFor(() => {
      expect(walletApi.topUp).toHaveBeenCalledWith('u-cust-001', 100, 'Quick top-up ₹100');
      expect(screen.getByText('₹350.00')).toBeInTheDocument();
    });
  });
});

