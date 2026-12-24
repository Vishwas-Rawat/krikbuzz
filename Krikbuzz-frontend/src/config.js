// Where the backend lives.
// Dev: empty, so "/api/..." and "/ws" go through the Vite proxy to localhost:8080.
// Prod: build with VITE_API_URL=https://krikbuzz-api-ce0k.onrender.com
export const API_BASE = import.meta.env.VITE_API_URL || '';

// WebSocket address for a path like "/ws?matchId=demo&since=40".
// https -> wss and http -> ws, because a secure page must use a secure socket.
export function wsUrl(path) {
  const base = API_BASE || window.location.origin;
  return base.replace(/^http/, 'ws') + path;
}
