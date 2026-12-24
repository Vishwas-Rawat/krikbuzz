import { Avatar } from './Icons';

// Live leaderboard: the server pushes a new one after every scored over.
export default function Leaderboard({ entries, user }) {
  return (
    <section className="card leaderboard" aria-label="Leaderboard">
      <p className="section-title">Leaderboard</p>
      {entries.length === 0 ? (
        <p className="muted">No points yet. Make a guess and be the first on the board.</p>
      ) : (
        <ol>
          {entries.map((e) => (
            <li key={e.userId} className={user && user.id === e.userId ? 'me' : undefined}>
              <span className="lb-rank">{e.rank}</span>
              <Avatar avatar={e.avatar} name={e.name} size={32} />
              <span className="lb-name">
                {e.name}
                {user && user.id === e.userId && <span className="lb-you"> (you)</span>}
              </span>
              <span className="lb-points">{e.points}</span>
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}
