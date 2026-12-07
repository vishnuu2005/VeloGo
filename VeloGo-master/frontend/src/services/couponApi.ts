export interface ValidateCouponRequest {
  code: string;
  fareAmount: number;
}

export interface ValidateCouponResponse {
  valid: boolean;
  code: string;
  discountAmount: number;
  finalFare: number;
  message: string;
}

const COUPONS_BASE = '/api/coupons';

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

  const response = await fetch(`${COUPONS_BASE}${path}`, {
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

export const couponApi = {
  validate: (data: ValidateCouponRequest) =>
    request<ValidateCouponResponse>('/validate', {
      method: 'POST',
      body: JSON.stringify(data),
    }),
};

