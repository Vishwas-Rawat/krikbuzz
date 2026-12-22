import { api } from './client';

// The 3 auth APIs from the backend. Each returns the JSON reply.
export const authApi = {
  // POST /api/auth/signup -> { token, user }
  signup: ({ email, password, name, nickname, avatar }) =>
    api('/api/auth/signup', { method: 'POST', body: { email, password, name, nickname, avatar } }),

  // POST /api/auth/login -> { token, user }
  login: ({ email, password }) =>
    api('/api/auth/login', { method: 'POST', body: { email, password } }),

  // GET /api/auth/me -> user (needs the token)
  me: () => api('/api/auth/me'),
};
