import { useEffect, useState } from 'react';
import { predictionsApi } from '../api/predictions';
import { BUCKETS, openOver } from '../utils/score';
import InfoTip from './InfoTip';

// Predict the runs of the next over (rule M4).
// Shows: which over is open, the 3 buckets, your guess, and your last results.
export default function PredictPanel({ matchId, match, score, balls, user, onSignIn, boardVersion }) {
  const [mine, setMine] = useState([]); // my predictions, newest first
  const [choice, setChoice] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const open = openOver(score, balls[0], match.oversPerInnings);
  const openKey = open ? `${score.gameNo}-${open.innings}-${open.over}` : 'closed';

  // Load my predictions when I log in, and again after every scored over (points arrive)
  useEffect(() => {
    if (!user) return;
    predictionsApi
      .mine(matchId)
      .then((r) => setMine(r.predictions))
      .catch(() => {});
  }, [user, matchId, boardVersion]);

  // A new over opened: clear the old choice and message
  useEffect(() => {
    setChoice(null);
    setError('');
  }, [openKey]);

  if (!user) {
    return (
      <section className="card predict">
        <p className="section-title">Predict the next over</p>
        <p className="muted">Guess the runs of each over. Right bucket = 10 points, next to it = 3.</p>
        <button className="btn btn-primary" onClick={onSignIn}>Log in to predict</button>
      </section>
    );
  }

  const already = open
    ? mine.find((p) => p.gameNo === score.gameNo && p.innings === open.innings && p.over === open.over)
    : null;

  async function submit() {
    if (!choice || !open) return;
    setBusy(true);
    setError('');
    try {
      const saved = await predictionsApi.place(matchId, { innings: open.innings, over: open.over, bucket: choice });
      setMine((list) => [saved, ...list]);
    } catch (err) {
      setError(err.message); // e.g. "Over has already started"
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="card predict" aria-label="Predict the next over">
      <div className="card-head">
        <p className="section-title">Predict the next over</p>
        <InfoTip label="How points work">
          Right bucket: +10. Just next to it (e.g. 6-10 when it was 0-5 or 11+): +3. Closes when the
          first ball of the over is bowled.
        </InfoTip>
      </div>

      {!open && <p className="muted">No more overs to predict in this game. Predictions open again when the next game starts.</p>}

      {open && already && (
        <p className="predict-locked">
          Your guess for {open.innings === 1 ? '1st' : '2nd'} innings, over {open.over}:{' '}
          <strong>{already.bucket}</strong> runs. Locked in, wait for the over.
        </p>
      )}

      {open && !already && (
        <>
          <p className="predict-over">
            How many runs in {open.innings === 1 ? '1st' : '2nd'} innings, <strong>over {open.over}</strong>?
          </p>
          <div className="bucket-row" role="radiogroup" aria-label="Runs in the over">
            {BUCKETS.map((b) => (
              <button
                key={b}
                type="button"
                role="radio"
                aria-checked={choice === b}
                className={choice === b ? 'bucket selected' : 'bucket'}
                onClick={() => setChoice(b)}
              >
                {b}
              </button>
            ))}
          </div>
          {error && <p className="field-error" role="alert">{error}</p>}
          <button className="btn btn-primary" disabled={!choice || busy} onClick={submit}>
            {busy ? 'Saving…' : 'Lock in my guess'}
          </button>
        </>
      )}

      {mine.length > 0 && (
        <>
          <p className="section-title mine-title">My guesses</p>
          <ul className="mine">
            {mine.slice(0, 6).map((p) => (
              <li key={p.id}>
                <span>Game {p.gameNo} · Inn {p.innings} · Over {p.over}</span>
                <span className="mine-bucket">{p.bucket}</span>
                <span className={p.points == null ? 'pts pending' : p.points > 0 ? 'pts win' : 'pts'}>
                  {resultText(p.points)}
                </span>
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  );
}

// Plain words for the result, so fans don't need to know the bucket rule
function resultText(points) {
  if (points == null) return 'waiting';
  if (points === 10) return 'Right! +10';
  if (points === 3) return 'Close +3';
  return 'Missed 0';
}
