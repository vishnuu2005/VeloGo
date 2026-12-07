export type RidePoolStatus = 'OPEN' | 'FULL' | 'CLOSED';

export interface RidePool {
  id: string;
  originArea: string;
  destinationArea: string;
  departureTime: string;
  maxSeats: number;
  availableSeats: number;
  status: RidePoolStatus;
}

export interface CreateRidePoolRequest {
  originArea: string;
  destinationArea: string;
  departureTime: string;
  maxSeats: number;
}

const POOLS_BASE = '/api/pools';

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

  const response = await fetch(`${POOLS_BASE}${path}`, {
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

export const ridePoolApi = {
  listOpen: (origin?: string, destination?: string) => {
    const params = new URLSearchParams();
    if (origin?.trim()) params.set('origin', origin.trim());
    if (destination?.trim()) params.set('destination', destination.trim());
    const qs = params.toString();
    return request<RidePool[]>(qs ? `?${qs}` : '');
  },

  create: (data: CreateRidePoolRequest) =>
    request<RidePool>('', {
      method: 'POST',
      body: JSON.stringify(data),
    }),

  join: (id: string) =>
    request<RidePool>(`/${encodeURIComponent(id)}/join`, {
      method: 'POST',
    }),

  leave: (id: string) =>
    request<RidePool>(`/${encodeURIComponent(id)}/leave`, {
      method: 'POST',
    }),
};
