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
  // The game the open over belongs to: this one, or the next one when this game is done
  const openGame = open && score ? score.gameNo + (open.nextGame ? 1 : 0) : null;
  const openKey = open ? `${openGame}-${open.innings}-${open.over}` : 'closed';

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
    ? mine.find((p) => p.gameNo === openGame && p.innings === open.innings && p.over === open.over)
    : null;

  // Innings 2: over 1 of the NEXT game can be guessed too, any time (the game may end early).
  // Not needed when the main slot already is that over (game finished).
  const showNext = score && score.innings === 2 && !(open && open.nextGame);
  const nextAlready = showNext
    ? mine.find((p) => p.gameNo === score.gameNo + 1 && p.innings === 1 && p.over === 1)
    : null;

  async function place(innings, over, bucket) {
    const saved = await predictionsApi.place(matchId, { innings, over, bucket });
    setMine((list) => [saved, ...list]);
  }

  async function submit() {
    if (!choice || !open) return;
    setBusy(true);
    setError('');
    try {
      await place(open.innings, open.over, choice);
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
          Your guess for {open.nextGame ? 'the next game, ' : ''}{open.innings === 1 ? '1st' : '2nd'} innings, over {open.over}:{' '}
          <strong>{already.bucket}</strong> runs. Locked in, wait for the over.
        </p>
      )}

      {open && !already && (
        <>
          <p className="predict-over">
            How many runs in {open.nextGame ? 'the next game, ' : ''}{open.innings === 1 ? '1st' : '2nd'} innings, <strong>over {open.over}</strong>?
          </p>
          <BucketPicker value={choice} onPick={setChoice} />
          {error && <p className="field-error" role="alert">{error}</p>}
          <button className="btn btn-primary" disabled={!choice || busy} onClick={submit}>
            {busy ? 'Saving…' : 'Lock in my guess'}
          </button>
        </>
      )}

      {showNext && <NextGameGuess already={nextAlready} onPlace={(bucket) => place(1, 1, bucket)} />}

      {mine.length > 0 && (
        <>
          <p className="section-title mine-title">My guesses</p>
          <ul className="mine">
            {/* This game and older: newest over on top */}
            {byOver(mine.filter((p) => !isUpcoming(p, score))).slice(0, 6).map((p) => (
              <li key={p.id}>
                <span>Game {p.gameNo} · Inn {p.innings} · Over {p.over}</span>
                <span className="mine-bucket">{p.bucket}</span>
                <span className={p.points == null ? 'pts pending' : p.points > 0 ? 'pts win' : 'pts'}>
                  {resultText(p.points)}
                </span>
              </li>
            ))}
            {/* Next game's guess: at the bottom in its own colour. When that game starts it isn't
                "upcoming" any more, so it moves up with the others. */}
            {mine.filter((p) => isUpcoming(p, score)).map((p) => (
              <li key={p.id} className="mine-upcoming">
                <span>Next game · Inn {p.innings} · Over {p.over}</span>
                <span className="mine-bucket">{p.bucket}</span>
                <span className="pts upcoming">Upcoming</span>
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  );
}

// The 3 bucket buttons, used by both guess boxes
function BucketPicker({ value, onPick, small }) {
  return (
    <div className={small ? 'bucket-row bucket-row-small' : 'bucket-row'} role="radiogroup" aria-label="Runs in the over">
      {BUCKETS.map((b) => (
        <button
          key={b}
          type="button"
          role="radio"
          aria-checked={value === b}
          className={value === b ? 'bucket selected' : 'bucket'}
          onClick={() => onPick(b)}
        >
          {b}
        </button>
      ))}
    </div>
  );
}

// Small extra box in innings 2: guess over 1 of the next game early
function NextGameGuess({ already, onPlace }) {
  const [pick, setPick] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function save() {
    if (!pick) return;
    setBusy(true);
    setError('');
    try {
      await onPlace(pick);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="next-guess">
      <p className="next-guess-title">Next game · over 1</p>
      {already ? (
        <p className="muted">Your guess: <strong>{already.bucket}</strong> runs. Locked in.</p>
      ) : (
        <>
          <p className="muted">Guess it now, before this game ends.</p>
          <BucketPicker value={pick} onPick={setPick} small />
          {error && <p className="field-error" role="alert">{error}</p>}
          <button className="btn btn-soft next-guess-btn" disabled={!pick || busy} onClick={save}>
            {busy ? 'Saving…' : 'Lock in'}
          </button>
        </>
      )}
    </div>
  );
}

// A guess for a game that hasn't started yet (the next game's over 1)
function isUpcoming(p, score) {
  return score != null && p.gameNo > score.gameNo;
}

// Newest over first: game, then innings, then over (not the order they were placed in).
function byOver(list) {
  return [...list].sort((a, b) => b.gameNo - a.gameNo || b.innings - a.innings || b.over - a.over);
}

// Plain words for the result, so fans don't need to know the bucket rule
function resultText(points) {
  if (points == null) return 'waiting';
  if (points === 10) return 'Right! +10';
  if (points === 3) return 'Close +3';
  return 'Missed 0';
}
