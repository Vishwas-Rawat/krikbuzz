// Offline scorecard (bonus): the last score is saved in the browser, so the page can show it
// when there is no internet (or the server can't be reached).
// Only public match data is saved here: the score and the last few balls. Nothing private.

const key = (matchId) => `krikbuzz_last_${matchId}`;
const KEEP_BALLS = 30;

export function saveSnapshot(matchId, { match, score, balls, lastResult }) {
  try {
    const data = { match, score, balls: balls.slice(0, KEEP_BALLS), lastResult, savedAt: Date.now() };
    localStorage.setItem(key(matchId), JSON.stringify(data));
  } catch {
    // Storage full or blocked (private mode): the offline copy is just extra, so skip it
  }
}

export function loadSnapshot(matchId) {
  try {
    const raw = localStorage.getItem(key(matchId));
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

// "12:20 pm" from a time in ms
export function timeText(ms) {
  return new Date(ms).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
}
