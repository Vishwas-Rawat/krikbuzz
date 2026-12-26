import { api } from './client';

// AI features (rule M6).
export const aiApi = {
  // GET /api/matches/demo/commentary?since=40 -> { commentary: [{ seq, text, source }] } (public)
  commentary: (id, since) => api(`/api/matches/${encodeURIComponent(id)}/commentary?since=${since}`),

  // POST /api/matches/demo/ask {question} -> { answer } (public, 10 questions per 30 s)
  ask: (id, question) => api(`/api/matches/${encodeURIComponent(id)}/ask`, { method: 'POST', body: { question } }),
};
