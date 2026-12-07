export type LostItemStatus = 'REPORTED' | 'FOUND' | 'RETURNED';

export interface LostItemReportResponse {
  id: string;
  rideId: string | null;
  userId: string;
  itemDescription: string;
  status: LostItemStatus;
  createdAt: string;
}

export interface CreateLostItemRequest {
  rideId?: string;
  userId: string;
  itemDescription: string;
}

const LOST_ITEMS_BASE = '/api/lost-items';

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

  const response = await fetch(`${LOST_ITEMS_BASE}${path}`, {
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

export const lostItemsApi = {
  create: (data: CreateLostItemRequest) =>
    request<LostItemReportResponse>('', {
      method: 'POST',
      body: JSON.stringify(data),
    }),

  getByUserId: (userId: string) =>
    request<LostItemReportResponse[]>(`/user/${encodeURIComponent(userId)}`),

  updateStatus: (id: string, status: LostItemStatus) =>
    request<LostItemReportResponse>(`/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
};

