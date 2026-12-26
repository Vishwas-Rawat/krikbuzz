import { useRef } from 'react';
import { gameResult } from '../utils/score';

// The dark green scoreboard: who is batting, runs/wickets, overs and run rate.
export default function Scoreboard({ match, score, status, lastBall }) {
  const batting = score.innings === 1 ? match.teamA : match.teamB;
  const bowling = score.innings === 1 ? match.teamB : match.teamA;

  // Remember the ball that was newest when the page opened, so we only celebrate NEW balls
  const firstSeq = useRef(lastBall ? lastBall.seq : null);
  const flash = lastBall && lastBall.seq !== firstSeq.current ? flashFor(lastBall) : null;

  return (
    <section className="scoreboard" aria-label="Scoreboard">
      {/* FOUR! / SIX! / WICKET! pops up for a moment. key = seq, so each new ball starts it again. */}
      {flash && (
        <span key={lastBall.seq} className={`sb-flash flash-${flash.kind}`} aria-hidden="true">
          {flash.text}
        </span>
      )}

      {/* Laptop and desktop get their own wide layout. CSS shows only one of the two. */}
      <DeskBoard match={match} score={score} status={status} batting={batting} bowling={bowling} />

      <div className="sb-phone">
      <div className="sb-left">
      <div className="sb-top">
        <span className={`sb-status sb-${status}`}>
          {statusText(status)}
        </span>
        <span className="sb-sim">Simulated match · Game {score.gameNo}</span>
      </div>

      <p className="sb-teams">
        {match.teamA} <span className="muted-light">vs</span> {match.teamB}
      </p>

      <div className="sb-main">
        <div>
          <p className="sb-batting">{batting} batting</p>
          <p className="sb-score">
            {score.runs}/{score.wickets}
          </p>
        </div>
        <p className="sb-innings">{score.innings === 1 ? '1st' : '2nd'} innings</p>
      </div>
      </div>

      <div className="sb-right">
      {score.target != null && <Chase match={match} score={score} />}

      <dl className="sb-tiles">
        <div>
          <dt>Overs</dt>
          <dd>
            {score.overs} <span className="sb-of">/ {match.oversPerInnings}</span>
          </dd>
        </div>
        <div>
          <dt>Run rate</dt>
          <dd>{score.runRate.toFixed(2)}</dd>
        </div>
        <div>
          <dt>Bowling</dt>
          <dd className="sb-small">{bowling}</dd>
        </div>
      </dl>
      </div>
      </div>
    </section>
  );
}

// Innings 2 only: "Target 58 · Need 12 from 9 balls", or the result when the game is over
function Chase({ match, score }) {
  const result = gameResult(score, match);
  const need = score.target - score.runs;
  const ballsLeft = match.oversPerInnings * 6 - score.legalBalls;
  const text = result || `Need ${need} from ${ballsLeft} ${ballsLeft === 1 ? 'ball' : 'balls'}`;

  return (
    <p className={`sb-chase${result ? ' sb-result' : ''}`}>
      <span>Target <strong>{score.target}</strong></span>
      <span>{text}</span>
    </p>
  );
}

// Wide scoreboard for laptops: a top strip, then the score and one stats box.
// In innings 2 a chase bar sits in the middle and the stats box gets smaller.
function DeskBoard({ match, score, status, batting, bowling }) {
  const chasing = score.target != null;
  const ballsLeft = Math.max(match.oversPerInnings * 6 - score.legalBalls, 0);
  const result = chasing ? gameResult(score, match) : null;
  const need = chasing ? score.target - score.runs : 0;
  const percent = chasing ? Math.min(100, Math.round((score.runs / score.target) * 100)) : 0;
  const requiredRate = chasing && !result && ballsLeft > 0 ? ((need * 6) / ballsLeft).toFixed(2) : null;

  return (
    <div className="sb-desk">
      <div className="sbd-strip">
        <span className={`sb-status sb-${status}`}>{statusText(status)}</span>
        <span className="sbd-match">
          {match.teamA} <span className="muted-light">vs</span> {match.teamB}
        </span>
        <span className="sbd-meta">
          Simulated match · Game {score.gameNo} · {score.innings === 1 ? '1st' : '2nd'} innings
        </span>
      </div>

      <div className={chasing ? 'sbd-body is-chase' : 'sbd-body'}>
        <div className="sbd-score">
          <p className="sbd-label">{batting} batting</p>
          <p className="sb-score">
            {score.runs}<span className="sbd-slash">/</span>{score.wickets}
          </p>
          <p className="sbd-overs">
            {score.overs} <span>of {match.oversPerInnings} overs</span>
          </p>
        </div>

        {chasing && (
          <div className="sbd-progress">
            <p className="sbd-label">Chasing {score.target}</p>
            <div className="sbd-bar" aria-hidden="true">
              <span className={result ? 'done' : undefined} style={{ width: `${percent}%` }} />
            </div>
            <p className={`sbd-line${result ? ' sbd-result' : ''}`}>
              {result || <>Need <strong>{need}</strong> from <strong>{ballsLeft}</strong> {ballsLeft === 1 ? 'ball' : 'balls'}</>}
            </p>
          </div>
        )}

        <div className="sbd-stats-wrap">
          <dl className="sbd-stats">
            <div>
              <dt>Run rate</dt>
              <dd>{score.runRate.toFixed(2)}</dd>
            </div>
            <div>
              <dt>{requiredRate ? 'Req. rate' : 'Wickets left'}</dt>
              <dd>{requiredRate || 10 - score.wickets}</dd>
            </div>
            <div>
              <dt>Bowling</dt>
              <dd className="sb-small">{bowling}</dd>
            </div>
          </dl>
        </div>
      </div>
    </div>
  );
}

// Which balls get a big word on the scoreboard
function flashFor(ball) {
  if (ball.wicket) return { kind: 'wicket', text: 'WICKET!' };
  if (ball.runs === 6 && !ball.extra) return { kind: 'six', text: 'SIX!' };
  if (ball.runs === 4 && !ball.extra) return { kind: 'four', text: 'FOUR!' };
  return null;
}

// The small badge on the scoreboard
function statusText(status) {
  if (status === 'live') return 'LIVE';
  if (status === 'offline') return 'OFFLINE';
  return 'Reconnecting…';
}
