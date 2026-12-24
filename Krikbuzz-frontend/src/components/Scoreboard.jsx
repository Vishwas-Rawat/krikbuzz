// The dark green scoreboard: who is batting, runs/wickets, overs and run rate.
export default function Scoreboard({ match, score, status }) {
  const batting = score.innings === 1 ? match.teamA : match.teamB;
  const bowling = score.innings === 1 ? match.teamB : match.teamA;

  return (
    <section className="scoreboard" aria-label="Scoreboard">
      <div className="sb-left">
      <div className="sb-top">
        <span className={`sb-status sb-${status}`}>
          {status === 'live' ? 'LIVE' : 'Reconnecting…'}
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
    </section>
  );
}

// Innings 2 only: "Target 58 · Need 12 from 9 balls"
function Chase({ match, score }) {
  const need = score.target - score.runs;
  const ballsLeft = match.oversPerInnings * 6 - score.legalBalls;
  let text;
  const over = ballsLeft <= 0 || score.wickets >= 10; // no balls or no wickets left
  if (need <= 0) text = `${match.teamB} won`;
  else if (over && need === 1) text = 'Match tied';     // scores level
  else if (over) text = `${match.teamA} won`;
  else text = `Need ${need} from ${ballsLeft} ${ballsLeft === 1 ? 'ball' : 'balls'}`;

  return (
    <p className="sb-chase">
      <span>Target <strong>{score.target}</strong></span>
      <span>{text}</span>
    </p>
  );
}
