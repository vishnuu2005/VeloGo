import { describe, it, expect, vi } from 'vitest';
import '@testing-library/jest-dom/vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { FareCard } from '../FareCard';
import { CategoryEstimate } from '../../types';

describe('FareCard Component', () => {
  const mockEstimate: CategoryEstimate = {
    category: 'BIKE',
    categoryName: 'VeloGo Bike',
    etaText: '2 mins away',
    distanceKm: 4.5,
    durationMinutes: 12,
    baseFare: 25.0,
    distanceCharge: 40.5,
    timeCharge: 18.0,
    bookingFee: 5.0,
    taxAmount: 4.43,
    discountAmount: 20.0,
    totalFare: 72.93,
    isAvailable: true,
  };

  it('renders category name, estimated fare, and live ETA tag', () => {
    const handleSelect = vi.fn();
    render(<FareCard estimate={mockEstimate} isSelected={false} onSelect={handleSelect} />);

    expect(screen.getByText('VeloGo Bike')).toBeInTheDocument();
    expect(screen.getByText('₹72.93')).toBeInTheDocument();
    expect(screen.getByText('2 mins away')).toBeInTheDocument();
  });

  it('calls onSelect when clicked', () => {
    const handleSelect = vi.fn();
    render(<FareCard estimate={mockEstimate} isSelected={false} onSelect={handleSelect} />);

    fireEvent.click(screen.getByText('VeloGo Bike'));
    expect(handleSelect).toHaveBeenCalledTimes(1);
  });

  it('toggles fare breakdown on click', () => {
    const handleSelect = vi.fn();
    render(<FareCard estimate={mockEstimate} isSelected={true} onSelect={handleSelect} />);

    const breakdownBtn = screen.getByText(/Breakdown/i);
    fireEvent.click(breakdownBtn);

    expect(screen.getByText('Base Fare')).toBeInTheDocument();
    expect(screen.getByText('Platform & Safety Fee')).toBeInTheDocument();
    expect(screen.getByText('Promotional Discount')).toBeInTheDocument();
    expect(screen.getByTestId('promotional-discount-row')).toHaveTextContent('-₹20.00');
  });

  it('renders WOMEN_BIKE category with Women-Only badge and special styling', () => {
    const womenEstimate: CategoryEstimate = {
      category: 'WOMEN_BIKE',
      categoryName: 'Women-Only Bike',
      etaText: '4 mins away',
      distanceKm: 4.5,
      durationMinutes: 12,
      baseFare: 25.0,
      distanceCharge: 40.5,
      timeCharge: 18.0,
      bookingFee: 5.0,
      taxAmount: 4.43,
      discountAmount: 0.0,
      totalFare: 92.93,
      isAvailable: true,
    };

    const handleSelect = vi.fn();
    render(<FareCard estimate={womenEstimate} isSelected={true} onSelect={handleSelect} />);

    expect(screen.getByText('Women-Only Bike')).toBeInTheDocument();
    const badges = screen.getAllByText(/Women-Only/i);
    expect(badges.length).toBeGreaterThanOrEqual(2); // Category title and Badge
    expect(screen.getByText('₹92.93')).toBeInTheDocument();
  });

  it('displays unavailable state for WOMEN_BIKE when no captain is nearby', () => {
    const unavailableEstimate: CategoryEstimate = {
      category: 'WOMEN_BIKE',
      categoryName: 'Women-Only Bike',
      etaText: 'No captains nearby',
      distanceKm: 4.5,
      durationMinutes: 12,
      baseFare: 25.0,
      distanceCharge: 40.5,
      timeCharge: 18.0,
      bookingFee: 5.0,
      taxAmount: 4.43,
      discountAmount: 0.0,
      totalFare: 92.93,
      isAvailable: false,
    };

    const handleSelect = vi.fn();
    render(<FareCard estimate={unavailableEstimate} isSelected={false} onSelect={handleSelect} />);

    expect(screen.getByText('No captains nearby')).toBeInTheDocument();
  });

  // jsdom does not synthesize native <button> click events from raw keyDown/keyUp dispatches;
  // verify neither keyDown nor keyUp is prevented (which broke PR #97) and trigger native activation.
  const activateNativeButtonWithKey = (button: HTMLButtonElement, key: 'Enter' | ' ') => {
    button.focus();
    expect(button).toHaveFocus();
    const keyDownAllowed = fireEvent.keyDown(button, { key });
    const keyUpAllowed = fireEvent.keyUp(button, { key });
    expect(keyDownAllowed).toBe(true);
    expect(keyUpAllowed).toBe(true);
    if ((key === 'Enter' && keyDownAllowed) || (key === ' ' && keyDownAllowed && keyUpAllowed)) {
      fireEvent.click(button);
    }
  };

  it('exposes aria-pressed on native selection button and supports click, Enter, and Space', () => {
    const handleSelect = vi.fn();
    const { rerender } = render(<FareCard estimate={mockEstimate} isSelected={false} onSelect={handleSelect} />);

    const selectBtn = screen.getByRole('button', { name: /VeloGo Bike/i }) as HTMLButtonElement;
    expect(selectBtn).toHaveAttribute('type', 'button');
    expect(selectBtn).toHaveAttribute('aria-pressed', 'false');

    fireEvent.click(selectBtn);
    activateNativeButtonWithKey(selectBtn, 'Enter');
    activateNativeButtonWithKey(selectBtn, ' ');
    expect(handleSelect).toHaveBeenCalledTimes(3);

    const breakdownBtn = screen.getByRole('button', { name: /Breakdown/i });
    expect(breakdownBtn).toHaveAttribute('aria-expanded', 'false');
    expect(screen.queryByText('Base Fare')).not.toBeInTheDocument();

    rerender(<FareCard estimate={mockEstimate} isSelected={true} onSelect={handleSelect} />);
    expect(selectBtn).toHaveAttribute('aria-pressed', 'true');
  });

  it('activates Breakdown via click, Enter, and Space with aria-expanded and aria-controls without calling onSelect', () => {
    const handleSelect = vi.fn();
    render(<FareCard estimate={mockEstimate} isSelected={false} onSelect={handleSelect} />);

    const breakdownBtn = screen.getByRole('button', { name: /Breakdown/i }) as HTMLButtonElement;
    const controlsId = breakdownBtn.getAttribute('aria-controls');
    expect(controlsId).toBeTruthy();
    expect(breakdownBtn).toHaveAttribute('aria-expanded', 'false');

    fireEvent.click(breakdownBtn);
    expect(breakdownBtn).toHaveAttribute('aria-expanded', 'true');
    const detailsPanel = controlsId ? document.getElementById(controlsId) : null;
    expect(detailsPanel).toBeInTheDocument();
    expect(detailsPanel).toContainElement(screen.getByText('Base Fare'));

    activateNativeButtonWithKey(breakdownBtn, 'Enter');
    expect(breakdownBtn).toHaveAttribute('aria-expanded', 'false');
    expect(screen.queryByText('Base Fare')).not.toBeInTheDocument();

    activateNativeButtonWithKey(breakdownBtn, ' ');
    expect(breakdownBtn).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByText('Base Fare')).toBeInTheDocument();

    expect(handleSelect).not.toHaveBeenCalled();
  });

  it('exposes selection and Breakdown as independent tab-reachable controls with no nested interactive elements', () => {
    const handleSelect = vi.fn();
    render(<FareCard estimate={mockEstimate} isSelected={false} onSelect={handleSelect} />);

    const buttons = screen.getAllByRole('button') as HTMLButtonElement[];
    expect(buttons).toHaveLength(2);
    const [selectBtn, breakdownBtn] = buttons;

    expect(selectBtn.tabIndex).toBe(0);
    expect(breakdownBtn.tabIndex).toBe(0);
    expect(selectBtn.compareDocumentPosition(breakdownBtn) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();

    selectBtn.focus();
    expect(selectBtn).toHaveFocus();
    breakdownBtn.focus();
    expect(breakdownBtn).toHaveFocus();

    expect(selectBtn.contains(breakdownBtn)).toBe(false);
    expect(breakdownBtn.contains(selectBtn)).toBe(false);
    expect(selectBtn.querySelector('button, a, input, select, textarea, [tabindex], [role="button"]')).toBeNull();
    expect(breakdownBtn.querySelector('button, a, input, select, textarea, [tabindex], [role="button"]')).toBeNull();

    fireEvent.click(breakdownBtn);
    const detailsPanel = document.getElementById(breakdownBtn.getAttribute('aria-controls') || '');
    expect(detailsPanel).toBeInTheDocument();
    expect(selectBtn.contains(detailsPanel)).toBe(false);
  });
});
