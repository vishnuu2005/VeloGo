export interface MonthlyInsightStat {
  month: string;
  rideCount: number;
  spend: number;
}

export interface UserInsightsResponse {
  userId: string;
  monthlyRideCount: number;
  totalSpend: number;
  peakTravelDay: string;
  estimatedCo2SavedKg: number;
  monthlyBreakdown: MonthlyInsightStat[];
}

const INSIGHTS_BASE = '/api/insights';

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

  const response = await fetch(`${INSIGHTS_BASE}${path}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    throw new Error(`Request failed with status ${response.status}`);
  }

  return response.json() as Promise<T>;
}

export const insightsApi = {
  getUserInsights: (userId: string) =>
    request<UserInsightsResponse>(`/user/${encodeURIComponent(userId)}`),
};

