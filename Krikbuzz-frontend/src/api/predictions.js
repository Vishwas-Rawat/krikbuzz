import { api } from './client';

// Prediction APIs (rule M4).
export const predictionsApi = {
  // POST /api/matches/demo/predictions {innings, over, bucket} -> the saved prediction (needs a token)
  place: (id, { innings, over, bucket }) =>
    api(`/api/matches/${encodeURIComponent(id)}/predictions`, { method: 'POST', body: { innings, over, bucket } }),

  // GET /api/matches/demo/predictions/me -> { predictions: [...] } newest first (needs a token)
  mine: (id) => api(`/api/matches/${encodeURIComponent(id)}/predictions/me`),

  // GET /api/matches/demo/leaderboard -> { type, matchId, leaderboard: [...] } (public)
  leaderboard: (id) => api(`/api/matches/${encodeURIComponent(id)}/leaderboard`),

  // GET /api/matches/demo/leaderboard/me -> { me: { rank, points, ... } | null } (needs a token)
  myRank: (id) => api(`/api/matches/${encodeURIComponent(id)}/leaderboard/me`),
};
