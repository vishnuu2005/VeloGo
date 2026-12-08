import { describe, it, expect, vi, beforeEach } from 'vitest';
import '@testing-library/jest-dom/vitest';
import { render, screen, fireEvent, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { Navbar } from '../Navbar';
import { useAuth } from '../../context/AuthContext';

vi.mock('../../context/AuthContext', () => ({
  useAuth: vi.fn(),
}));

describe('Navbar Component', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('toggles mobile navigation drawer with aria-expanded and closes on Escape', () => {
    vi.mocked(useAuth).mockReturnValue({
      user: null,
      logout: vi.fn(),
    } as never);

    render(
      <MemoryRouter>
        <Navbar />
      </MemoryRouter>
    );

    const toggleBtn = screen.getByRole('button', { name: /Open navigation menu/i });
    expect(toggleBtn).toHaveAttribute('aria-expanded', 'false');

    fireEvent.click(toggleBtn);
    expect(toggleBtn).toHaveAttribute('aria-expanded', 'true');
    expect(document.getElementById('mobile-nav-menu')).toBeInTheDocument();

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(document.getElementById('mobile-nav-menu')).not.toBeInTheDocument();
  });

  it('renders customer dashboard links and logout button for authenticated customer', () => {
    const logoutMock = vi.fn();
    vi.mocked(useAuth).mockReturnValue({
      user: {
        id: 'u-1',
        fullName: 'Asha',
        role: 'ROLE_CUSTOMER',
      },
      logout: logoutMock,
    } as never);

    render(
      <MemoryRouter>
        <Navbar />
      </MemoryRouter>
    );

    expect(screen.getByText('My Dashboard')).toBeInTheDocument();
    const logoutBtn = screen.getByRole('button', { name: 'Logout' });
    fireEvent.click(logoutBtn);
    expect(logoutMock).toHaveBeenCalledTimes(1);
  });

  it('closes mobile menu and logs out when mobile Logout button is clicked', () => {
    const logoutMock = vi.fn();
    vi.mocked(useAuth).mockReturnValue({
      user: {
        id: 'u-1',
        fullName: 'Asha',
        email: 'asha@velogo.com',
        role: 'ROLE_CUSTOMER',
      },
      logout: logoutMock,
    } as never);

    render(
      <MemoryRouter>
        <Navbar />
      </MemoryRouter>
    );

    const toggleBtn = screen.getByRole('button', { name: /Open navigation menu/i });
    fireEvent.click(toggleBtn);
    const mobileMenu = document.getElementById('mobile-nav-menu');
    expect(mobileMenu).toBeInTheDocument();

    const mobileLogoutBtn = within(mobileMenu as HTMLElement).getByRole('button', { name: 'Logout' });
    expect(mobileLogoutBtn).toHaveAttribute('type', 'button');

    fireEvent.click(mobileLogoutBtn);
    expect(logoutMock).toHaveBeenCalledTimes(1);
    expect(document.getElementById('mobile-nav-menu')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Open navigation menu/i })).toHaveAttribute('aria-expanded', 'false');
  });
});
