export interface TrustedContact {
  id: string;
  userId: string;
  name: string;
  phone: string;
  relationship: string;
  isPrimary: boolean;
}

export interface CreateTrustedContactRequest {
  userId: string;
  name: string;
  phone: string;
  relationship: string;
  isPrimary: boolean;
}

export interface UpdateTrustedContactRequest {
  name?: string;
  phone?: string;
  relationship?: string;
  isPrimary?: boolean;
}

export interface SosAlertRequest {
  userId: string;
  location?: string;
  message?: string;
}

export interface SosAlertResponse {
  alertId: string;
  userId: string;
  location: string;
  message: string;
  notifiedCount: number;
  notifiedContacts: TrustedContact[];
  triggeredAt: string;
}

const BASE_URL = '/api/trusted-contacts';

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

  const response = await fetch(`${BASE_URL}${path}`, {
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

  if (response.status === 204 || !isJson) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

export const trustedContactsApi = {
  getByUserId: (userId: string) =>
    request<TrustedContact[]>(`/user/${encodeURIComponent(userId)}`),

  create: (data: CreateTrustedContactRequest) =>
    request<TrustedContact>('', {
      method: 'POST',
      body: JSON.stringify(data),
    }),

  update: (id: string, data: UpdateTrustedContactRequest) =>
    request<TrustedContact>(`/${encodeURIComponent(id)}`, {
      method: 'PUT',
      body: JSON.stringify(data),
    }),

  delete: (id: string) =>
    request<void>(`/${encodeURIComponent(id)}`, {
      method: 'DELETE',
    }),

  triggerSos: (data: SosAlertRequest) =>
    request<SosAlertResponse>('/sos', {
      method: 'POST',
      body: JSON.stringify(data),
    }),
};

