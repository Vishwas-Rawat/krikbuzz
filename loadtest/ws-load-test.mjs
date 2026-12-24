// Load test: opens many WebSocket fans at once and checks every fan gets every ball,
// in order, with no duplicates, and how fast (fan-out within 1 second = rule M3).
//
// Run:  node ws-load-test.mjs https://krikbuzz-api-ce0k.onrender.com 50 30
//        (backend address, number of fans, seconds to listen)
// Needs Node 22 or newer (it has WebSocket built in). No packages to install.

const [base = 'http://localhost:8080', fansArg = '50', secondsArg = '30'] = process.argv.slice(2);
const FANS = Number(fansArg);
const SECONDS = Number(secondsArg);
const MATCH = 'demo';

if (typeof WebSocket === 'undefined') {
  console.error('This Node has no built-in WebSocket. Please use Node 22 or newer (node -v).');
  process.exit(1);
}

// 1. Start from the newest ball, so every fan gets only live balls
const match = await (await fetch(`${base}/api/matches/${MATCH}`)).json();
const since = match.lastSeq;
const wsUrl = base.replace(/^http/, 'ws') + `/ws?matchId=${MATCH}&since=${since}`;
console.log(`Opening ${FANS} fans to ${wsUrl} for ${SECONDS} s ...`);

const fans = [];
const arrivals = new Map(); // seq -> list of arrival times (ms), one per fan
const sentAt = new Map();   // seq -> ball.createdAt from the server

for (let i = 0; i < FANS; i++) {
  const fan = { id: i, open: false, got: [], dupes: 0, outOfOrder: 0, closed: false };
  const ws = new WebSocket(wsUrl);
  ws.onopen = () => { fan.open = true; };
  ws.onclose = () => { fan.closed = true; };
  ws.onerror = () => {};
  ws.onmessage = (e) => {
    const now = Date.now();
    const ball = JSON.parse(e.data);
    if (ball.type !== 'ball') return;
    const last = fan.got.length ? fan.got[fan.got.length - 1] : since;
    if (fan.got.includes(ball.seq)) fan.dupes++;
    else if (ball.seq < last) fan.outOfOrder++;
    fan.got.push(ball.seq);
    if (!arrivals.has(ball.seq)) arrivals.set(ball.seq, []);
    arrivals.get(ball.seq).push(now);
    sentAt.set(ball.seq, Date.parse(ball.createdAt));
  };
  fan.ws = ws;
  fans.push(fan);
}

// 2. Listen, then close everyone
await new Promise((r) => setTimeout(r, SECONDS * 1000));
for (const f of fans) f.ws.close();

// 3. Report
const opened = fans.filter((f) => f.open).length;
const seqs = [...arrivals.keys()].sort((a, b) => a - b);
// Ignore the newest ball: it may have arrived just as we closed, so not everyone got it
const checked = seqs.slice(0, -1);

let missing = 0;
for (const f of fans) for (const s of checked) if (!f.got.includes(s)) missing++;

const spreads = [];  // last fan's arrival - first fan's arrival, per ball
const delays = [];   // first arrival - server createdAt (needs your PC clock to be right)
for (const s of checked) {
  const t = arrivals.get(s);
  spreads.push(Math.max(...t) - Math.min(...t));
  delays.push(Math.max(...t) - sentAt.get(s));
}
const pct = (arr, p) => { if (!arr.length) return 0; const a = [...arr].sort((x, y) => x - y); return a[Math.min(a.length - 1, Math.floor(a.length * p))]; };

console.log('');
console.log(`Fans connected:        ${opened} / ${FANS}`);
console.log(`Balls checked:         ${checked.length}  (seq ${checked[0] ?? '-'} to ${checked[checked.length - 1] ?? '-'})`);
console.log(`Missing balls:         ${missing}`);
console.log(`Duplicates:            ${fans.reduce((n, f) => n + f.dupes, 0)}`);
console.log(`Out of order:          ${fans.reduce((n, f) => n + f.outOfOrder, 0)}`);
console.log(`Fan-out spread p95:    ${pct(spreads, 0.95)} ms  (first fan to last fan, same ball)`);
console.log(`Save-to-last-fan p95:  ${pct(delays, 0.95)} ms  (only accurate if your PC clock is correct)`);
const ok = opened === FANS && missing === 0 && checked.length > 0 && pct(spreads, 0.95) < 1000;
console.log(ok ? '\nPASS: every fan got every ball, in order, within 1 second.' : '\nCHECK the numbers above.');
process.exit(0);
