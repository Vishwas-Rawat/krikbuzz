import { useState } from 'react';
import { ballChip, ballText } from '../utils/score';

const PAGE = 12; // about 2 overs at a time

// "This over" row: the balls of the newest over, oldest first, plus empty spots.
export function ThisOver({ balls }) {
  if (balls.length === 0) return null;
  const newest = balls[0];
  const over = [];
  for (const b of balls) {
    if (b.gameNo !== newest.gameNo || b.innings !== newest.innings || b.over !== newest.over) break;
    over.unshift(b);
  }
  let legal = 0;
  for (const b of over) if (!b.extra) legal++;
  const empty = Math.max(0, 6 - legal);

  return (
    <section className="card this-over" aria-label={`Over ${newest.over}`}>
      <p className="section-title">Over {newest.over}</p>
      <div className="chips">
        {over.map((b) => {
          const chip = ballChip(b);
          return <span key={b.seq} className={`chip chip-${chip.kind}`}>{chip.label}</span>;
        })}
        {Array.from({ length: empty }, (_, i) => (
          <span key={`e${i}`} className="chip chip-empty" aria-hidden="true" />
        ))}
      </div>
    </section>
  );
}

// Ball-by-ball list, newest on top. Shows 12 balls, "Show more" adds 12 more.
// A line marks where a new game started.
export default function BallList({ balls }) {
  const [shown, setShown] = useState(PAGE);

  if (balls.length === 0) {
    return (
      <section className="card ball-list empty">
        <p className="muted">No balls yet. The first ball is coming in a few seconds.</p>
      </section>
    );
  }

  const visible = balls.slice(0, shown);
  const hidden = balls.length - visible.length;

  return (
    <section className="card ball-list" aria-label="Ball by ball">
      <p className="section-title">Ball by ball</p>
      <ol>
        {visible.map((b, i) => {
          const chip = ballChip(b);
          const older = balls[i + 1];
          const gameStart = older && older.gameNo !== b.gameNo;
          return (
            <li key={b.seq}>
              <div className={`ball-row${i === 0 ? ' newest' : ''}`}>
                <span className="ball-over">Ov {b.over}</span>
                <span className={`chip chip-${chip.kind}`}>{chip.label}</span>
                <span className="ball-text">{ballText(b)}</span>
              </div>
              {gameStart && <p className="game-divider">Game {b.gameNo} started</p>}
            </li>
          );
        })}
      </ol>
      {hidden > 0 && (
        <button className="btn btn-soft" onClick={() => setShown(shown + PAGE)}>
          Show more ({hidden} older)
        </button>
      )}
    </section>
  );
}
