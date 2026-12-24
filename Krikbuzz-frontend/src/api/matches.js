import { api } from './client';

// The match APIs from the backend. Both are public (no token needed).
export const matchesApi = {
  // GET /api/matches/demo -> { id, teamA, teamB, status, oversPerInnings, lastSeq, score }
  get: (id) => api(`/api/matches/${encodeURIComponent(id)}`),

  // GET /api/matches/demo/balls?since=40 -> { balls: [41, 42, ...] } oldest first
  balls: (id, since) => api(`/api/matches/${encodeURIComponent(id)}/balls?since=${since}`),
};
