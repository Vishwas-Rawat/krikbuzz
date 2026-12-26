// Small helpers for the live screen.
// The score maths is the SAME as the backend's ScoreCalculator.java:
// runs include extras, wides and no-balls are not legal balls.

export function formatOvers(legalBalls) {
  return Math.floor(legalBalls / 6) + '.' + (legalBalls % 6); // 20 -> "3.2"
}

export function runRate(runs, legalBalls) {
  if (legalBalls === 0) return 0;
  return Math.round((runs * 6 * 100) / legalBalls) / 100; // 5 runs in 4 balls -> 7.5
}

// Adds one new ball to the score. A new game or a new innings starts from 0.
// target (innings 2 only) = innings 1 runs + 1, same as the backend.
export function applyBall(score, ball) {
  const fresh = !score || ball.gameNo !== score.gameNo || ball.innings !== score.innings;
  let target = score ? score.target : null;
  if (fresh) {
    const innings1Ended = score && score.gameNo === ball.gameNo && score.innings === 1 && ball.innings === 2;
    target = innings1Ended ? score.runs + 1 : null;
  }
  const s = fresh
    ? { gameNo: ball.gameNo, innings: ball.innings, runs: 0, wickets: 0, legalBalls: 0, target }
    : { ...score };

  s.runs += ball.runs;
  if (ball.wicket) s.wickets += 1;
  if (!ball.extra) s.legalBalls += 1; // extra is null, "wd" or "nb"
  s.overs = formatOvers(s.legalBalls);
  s.runRate = runRate(s.runs, s.legalBalls);
  return s;
}

// What the round chip shows, and which colour it gets.
export function ballChip(ball) {
  if (ball.wicket) return { label: 'W', kind: 'wicket' };
  if (ball.extra) return { label: ball.extra, kind: 'extra' }; // "wd" or "nb"
  if (ball.runs === 0) return { label: '•', kind: 'dot' };
  if (ball.runs === 4) return { label: '4', kind: 'four' };
  if (ball.runs === 6) return { label: '6', kind: 'six' };
  return { label: String(ball.runs), kind: 'run' };
}

// One line of text for a ball: "Starc to Kohli, FOUR"
export function ballText(ball) {
  let what;
  if (ball.wicket) what = 'OUT!';
  else if (ball.extra === 'wd') what = 'wide';
  else if (ball.extra === 'nb') what = 'no ball';
  else if (ball.runs === 0) what = 'no run';
  else if (ball.runs === 4) what = 'FOUR';
  else if (ball.runs === 6) what = 'SIX';
  else if (ball.runs === 1) what = '1 run';
  else what = ball.runs + ' runs';
  return `${ball.bowler} to ${ball.batter}, ${what}`;
}

function plural(n, word) {
  return `${n} ${word}${n === 1 ? '' : 's'}`;
}

// Who won, from an innings-2 score. Same rules as the backend's ScoreCalculator.result().
// Returns null if the game is still going.
export function gameResult(score, match) {
  if (!score || score.target == null) return null;
  const need = score.target - score.runs;
  const ballsLeft = match.oversPerInnings * 6 - score.legalBalls;
  const over = ballsLeft <= 0 || score.wickets >= 10;
  if (need <= 0) return `${match.teamB} won by ${plural(10 - score.wickets, 'wicket')}`;
  if (!over) return null;
  if (need === 1) return 'Match tied';
  return `${match.teamA} won by ${plural(need - 1, 'run')}`;
}

export const BUCKETS = ['0-5', '6-10', '11+'];

// Which over fans can guess right now: the next over that has NOT started.
// Same rules as the backend's PredictionRules.openOver().
// nextGame: true = this game is done (or in its last over), so it's over 1 of the next game.
export function openOver(score, lastBall, oversPerInnings) {
  if (!score) return null;
  const { innings, legalBalls, wickets, runs, target } = score;
  const inningsDone = legalBalls >= oversPerInnings * 6 || wickets >= 10 || (target != null && runs >= target);
  if (inningsDone) return innings === 1 ? { innings: 2, over: 1 } : NEXT_GAME;

  const over = Math.floor(legalBalls / 6) + 1; // the over the next legal ball belongs to
  const started =
    legalBalls % 6 !== 0 ||
    (lastBall != null && lastBall.gameNo === score.gameNo && lastBall.innings === innings && lastBall.over === over);
  if (!started) return { innings, over };
  if (over < oversPerInnings) return { innings, over: over + 1 };
  return innings === 1 ? { innings: 2, over: 1 } : NEXT_GAME;
}

const NEXT_GAME = { innings: 1, over: 1, nextGame: true };
