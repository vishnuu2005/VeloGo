import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import '@testing-library/jest-dom/vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { FavoritePlacesModule } from '../FavoritePlacesModule';
import { readExtendedCollection, StoredRecord } from '../../extendedFeatureStore';

interface StoredFavoritePlace extends StoredRecord {
  name: string;
  address: string;
  usageCount: number;
}

describe('FavoritePlacesModule', () => {
  const userId = 'u-cust-fav-1';
  const onNotice = vi.fn();
  const originalClipboardDescriptor = Object.getOwnPropertyDescriptor(navigator, 'clipboard');

  beforeEach(() => {
    window.localStorage.clear();
    vi.clearAllMocks();
  });

  afterEach(() => {
    window.localStorage.clear();
    if (originalClipboardDescriptor) {
      Object.defineProperty(navigator, 'clipboard', originalClipboardDescriptor);
    } else {
      Reflect.deleteProperty(navigator, 'clipboard');
    }
  });

  it('rejects saving when place name or address is blank', () => {
    render(<FavoritePlacesModule userId={userId} onNotice={onNotice} />);

    fireEvent.click(screen.getByRole('button', { name: /Save location/i }));

    expect(onNotice).toHaveBeenCalledWith('Enter a place name and address.', 'error');
    expect(readExtendedCollection(userId, 'favorite-places')).toHaveLength(0);
  });

  it('saves a favorite place, copies its address, and increments usageCount', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText },
      configurable: true,
    });

    render(<FavoritePlacesModule userId={userId} onNotice={onNotice} />);

    fireEvent.change(screen.getByLabelText(/Place name/i), { target: { value: 'Home' } });
    fireEvent.change(screen.getByLabelText(/Full address/i), { target: { value: '12 MG Road, Bengaluru' } });
    fireEvent.click(screen.getByRole('button', { name: /Save location/i }));

    expect(onNotice).toHaveBeenCalledWith('Favorite location saved.');
    expect(await screen.findByText('12 MG Road, Bengaluru')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Copy address/i }));

    expect(writeText).toHaveBeenCalledWith('12 MG Road, Bengaluru');
    await waitFor(() => {
      expect(onNotice).toHaveBeenCalledWith('Address copied to clipboard.');
    });

    const stored = readExtendedCollection<StoredFavoritePlace>(userId, 'favorite-places');
    expect(stored).toHaveLength(1);
    expect(stored[0].usageCount).toBe(1);
  });

  it('falls back to info notice when clipboard write rejects while still recording usage', async () => {
    const writeText = vi.fn().mockRejectedValue(new Error('Clipboard blocked'));
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText },
      configurable: true,
    });

    render(<FavoritePlacesModule userId={userId} onNotice={onNotice} />);

    fireEvent.change(screen.getByLabelText(/Place name/i), { target: { value: 'Office' } });
    fireEvent.change(screen.getByLabelText(/Full address/i), { target: { value: 'Outer Ring Road, Bengaluru' } });
    fireEvent.click(screen.getByRole('button', { name: /Save location/i }));

    fireEvent.click(await screen.findByRole('button', { name: /Copy address/i }));

    await waitFor(() => {
      expect(onNotice).toHaveBeenCalledWith('Outer Ring Road, Bengaluru', 'info');
    });

    const stored = readExtendedCollection<StoredFavoritePlace>(userId, 'favorite-places');
    expect(stored[0].usageCount).toBe(1);
  });

  it('falls back to info notice and increments usageCount once when navigator.clipboard is undefined', async () => {
    Object.defineProperty(navigator, 'clipboard', {
      value: undefined,
      configurable: true,
    });

    render(<FavoritePlacesModule userId={userId} onNotice={onNotice} />);

    fireEvent.change(screen.getByLabelText(/Place name/i), { target: { value: 'Airport' } });
    fireEvent.change(screen.getByLabelText(/Full address/i), { target: { value: 'Kempegowda International Airport' } });
    fireEvent.click(screen.getByRole('button', { name: /Save location/i }));

    fireEvent.click(await screen.findByRole('button', { name: /Copy address/i }));

    expect(onNotice).toHaveBeenCalledWith('Kempegowda International Airport', 'info');

    const stored = readExtendedCollection<StoredFavoritePlace>(userId, 'favorite-places');
    expect(stored).toHaveLength(1);
    expect(stored[0].usageCount).toBe(1);
  });
});
