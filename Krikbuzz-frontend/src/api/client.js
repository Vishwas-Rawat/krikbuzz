// One place for all calls to the backend.
// - adds the JSON headers
// - adds "Authorization: Bearer <token>" when we are logged in
// - turns an error reply like { "error": "...", "fields": {...} } into an ApiError

import { API_BASE } from '../config';

const TOKEN_KEY = 'krikbuzz_token';

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
};

export class ApiError extends Error {
  constructor(status, message, fields = {}) {
    super(message);
    this.status = status; // 400, 401, 409 ... (0 = server not reachable)
    this.fields = fields; // e.g. { password: "size must be between 6 and 72" }
  }
}

export async function api(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const token = tokenStore.get();
  if (token) headers.Authorization = `Bearer ${token}`;

  let res;
  try {
    // Dev: API_BASE is empty, so "/api/..." goes through the Vite proxy to localhost:8080.
    // Prod: API_BASE is the Render backend address.
    res = await fetch(API_BASE + path, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Is the backend running?');
  }

  const data = await res.json().catch(() => null);
  if (!res.ok) {
    throw new ApiError(res.status, data?.error || `Request failed (${res.status})`, data?.fields || {});
  }
  return data;
}
