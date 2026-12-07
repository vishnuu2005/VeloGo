export type WalletTransactionType = 'CREDIT' | 'DEBIT';

export interface WalletResponse {
  id: string;
  userId: string;
  balance: number;
  updatedAt: string;
}

export interface WalletTransaction {
  id: string;
  walletId: string;
  type: WalletTransactionType;
  amount: number;
  reference: string;
  createdAt: string;
}

const WALLET_BASE = '/api/wallet';

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = localStorage.getItem('velogo_token');

  const headers: Record<string, string> = {
    Accept: 'application/json',
    'Content-Type': 'application/json',
    ...((options.headers as Record<string, string>) || {}),
  };

  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const response = await fetch(`${WALLET_BASE}${path}`, {
    ...options,
    headers,
  });

  const contentType = response.headers.get('content-type') || '';
  const isJson = contentType.includes('application/json');

  if (!response.ok) {
    let errorMessage = `Request failed with status ${response.status}`;
    if (isJson) {
      try {
        const err = await response.json();
        if (err?.message) errorMessage = err.message;
      } catch {
        // ignore JSON parse error
      }
    }
    throw new Error(errorMessage);
  }

  return response.json() as Promise<T>;
}

export const walletApi = {
  getBalance: (userId: string) =>
    request<WalletResponse>(`/${encodeURIComponent(userId)}`),

  topUp: (userId: string, amount: number, reference = 'Quick top-up') =>
    request<WalletResponse>(`/${encodeURIComponent(userId)}/topup`, {
      method: 'POST',
      body: JSON.stringify({ amount, reference }),
    }),

  getTransactions: (userId: string) =>
    request<WalletTransaction[]>(`/${encodeURIComponent(userId)}/transactions`),
};
