import { api } from './client';

// Fan chat APIs (rule M5).
export const chatApi = {
  // GET /api/matches/demo/chat -> { messages: [...] } the latest 50, oldest first (public)
  latest: (id) => api(`/api/matches/${encodeURIComponent(id)}/chat`),

  // POST /api/matches/demo/chat {text} -> the saved message (needs a token)
  // Errors: 429 = too fast (5 in 10 s), 422 = blocked by moderation
  send: (id, text) => api(`/api/matches/${encodeURIComponent(id)}/chat`, { method: 'POST', body: { text } }),
};
