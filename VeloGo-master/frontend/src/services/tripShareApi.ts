export interface ShareTokenResponse {
  rideId: string;
  token: string;
  sharePath: string;
  expiresAt: string;
  active: boolean;
}

export interface SharedTripStatusResponse {
  rideId: string;
  pickupAddress: string;
  destAddress: string;
  status: string;
  etaMinutes: number | null;
  vehicleCategory: string;
  expiresAt: string;
}

const RIDES_BASE = '/api/rides';

async function request<T>(path: string, options: RequestInit = {}, withAuth = true): Promise<T> {
  const token = withAuth ? localStorage.getItem('velogo_token') : null;

  const headers: Record<string, string> = {
    Accept: 'application/json',
    'Content-Type': 'application/json',
    ...((options.headers as Record<string, string>) || {}),
  };

  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const response = await fetch(`${RIDES_BASE}${path}`, {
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

export const tripShareApi = {
  createShareToken: (rideId: string) =>
    request<ShareTokenResponse>(`/${encodeURIComponent(rideId)}/share`, {
      method: 'POST',
    }),

  getSharedTrip: (token: string) =>
    request<SharedTripStatusResponse>(`/shared/${encodeURIComponent(token)}`, {}, false),
};

