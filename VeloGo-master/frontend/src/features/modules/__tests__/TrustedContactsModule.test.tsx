import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import { TrustedContactsModule } from '../TrustedContactsModule';
import { trustedContactsApi } from '../../../services/trustedContactsApi';

vi.mock('../../../services/trustedContactsApi', () => ({
  trustedContactsApi: {
    getByUserId: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    delete: vi.fn(),
    triggerSos: vi.fn(),
  },
}));

describe('TrustedContactsModule', () => {
  const onNotice = vi.fn();

  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders contacts and triggers SOS via confirmation modal', async () => {
    vi.mocked(trustedContactsApi.getByUserId).mockResolvedValue([
      {
        id: 'tc-1',
        userId: 'u-cust-001',
        name: 'Sunita Sharma',
        phone: '+919876543299',
        relationship: 'FAMILY',
        isPrimary: true,
      },
    ]);
    vi.mocked(trustedContactsApi.triggerSos).mockResolvedValue({
      alertId: 'sos-99',
      userId: 'u-cust-001',
      location: 'MG Road',
      message: 'Help',
      notifiedCount: 1,
      notifiedContacts: [],
      triggeredAt: '2026-12-07T12:00:00',
    });

    render(<TrustedContactsModule userId="u-cust-001" onNotice={onNotice} />);
    expect((await screen.findAllByText('Sunita Sharma')).length).toBeGreaterThan(0);

    fireEvent.click(screen.getByRole('button', { name: /One-Tap SOS/i }));
    expect(screen.getByText(/Confirm Emergency SOS/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Send SOS Alert/i }));

    await waitFor(() => {
      expect(trustedContactsApi.triggerSos).toHaveBeenCalledWith(
        expect.objectContaining({ userId: 'u-cust-001' })
      );
      expect(screen.getByText(/Emergency SOS Alert Sent/i)).toBeInTheDocument();
    });
  });
});

