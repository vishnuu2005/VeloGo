export type ScheduledRideStatus = 'SCHEDULED' | 'CANCELLED' | 'COMPLETED';

export interface ScheduledRide {
  id: string;
  userId: string;
  pickupLocation: string;
  dropLocation: string;
  scheduledTime: string;
  status: ScheduledRideStatus;
  createdAt: string;
}

export interface CreateScheduledRideRequest {
  userId: string;
  pickupLocation: string;
  dropLocation: string;
  scheduledTime: string;
}

const SCHEDULED_RIDES_BASE = '/api/scheduled-rides';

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

  const response = await fetch(`${SCHEDULED_RIDES_BASE}${path}`, {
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
        // ignore JSON parse error on error response
      }
    }
    throw new Error(errorMessage);
  }

  if (response.status === 204 || !isJson) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

export const scheduledRidesApi = {
  create: (data: CreateScheduledRideRequest) =>
    request<ScheduledRide>('', {
      method: 'POST',
      body: JSON.stringify(data),
    }),

  getByUserId: (userId: string) =>
    request<ScheduledRide[]>(`/user/${encodeURIComponent(userId)}`),

  cancel: (id: string) =>
    request<ScheduledRide>(`/${encodeURIComponent(id)}/cancel`, {
      method: 'PATCH',
    }),

  delete: (id: string) =>
    request<void>(`/${encodeURIComponent(id)}`, {
      method: 'DELETE',
    }),
};

