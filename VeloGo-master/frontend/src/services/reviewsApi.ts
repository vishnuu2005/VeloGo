export interface CreateReviewRequest {
  rideId: string;
  driverId: string;
  riderId: string;
  rating: number;
  tags?: string[];
  comment?: string;
}

export interface ReviewResponse {
  id: string;
  rideId: string;
  driverId: string;
  riderId: string;
  rating: number;
  tags: string[];
  comment: string | null;
  createdAt: string;
}

export interface DriverRatingSummaryResponse {
  driverId: string;
  averageRating: number;
  totalReviews: number;
  recentReviews: ReviewResponse[];
}

const REVIEWS_BASE = '/api/reviews';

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

  const response = await fetch(`${REVIEWS_BASE}${path}`, {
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

export const reviewsApi = {
  submit: (data: CreateReviewRequest) =>
    request<ReviewResponse>('', {
      method: 'POST',
      body: JSON.stringify(data),
    }),

  getDriverSummary: (driverId: string) =>
    request<DriverRatingSummaryResponse>(`/driver/${encodeURIComponent(driverId)}/summary`),
};

