export interface FareWaypointInput {
  address: string;
  legDistanceKm?: number;
}

export interface DynamicFareEstimateRequest {
  pickup: string;
  drop: string;
  waypoints?: FareWaypointInput[];
  timestamp?: string;
}

export interface DynamicFareEstimateResponse {
  baseFare: number;
  distanceFare: number;
  timeFare: number;
  surgeMultiplier: number;
  totalFare: number;
  estimatedDistanceKm: number;
  estimatedDurationMinutes: number;
  peakWindowLabel: string;
}

const FARES_BASE = '/api/fares';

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

  const response = await fetch(`${FARES_BASE}${path}`, {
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

export const fareApi = {
  estimate: (data: DynamicFareEstimateRequest) =>
    request<DynamicFareEstimateResponse>('/estimate', {
      method: 'POST',
      body: JSON.stringify(data),
    }),
};

