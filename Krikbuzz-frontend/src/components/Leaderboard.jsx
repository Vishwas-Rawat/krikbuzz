import { Avatar } from './Icons';
import InfoTip from './InfoTip';

// Live leaderboard: the server pushes a new one after every scored over.
export default function Leaderboard({ entries, user }) {
  return (
    <section className="card leaderboard" aria-label="Leaderboard">
      <div className="card-head">
        <p className="section-title">Leaderboard</p>
        <InfoTip label="About the leaderboard">
          Top 20 fans by points in this match. It updates by itself after every over.
        </InfoTip>
      </div>
      {entries.length === 0 ? (
        <p className="muted">No points yet. Make a guess and be the first on the board.</p>
      ) : (
        <ol>
          <li className="lb-head" aria-hidden="true">
            <span className="lb-rank">#</span>
            <span className="lb-name">Fan</span>
            <span className="lb-points">Pts</span>
          </li>
          {entries.map((e, i) => (
            <li
              key={e.userId}
              className={user && user.id === e.userId ? 'me' : undefined}
              style={{ animationDelay: `${i * 40}ms` }}
            >
              <span className="lb-rank">{e.rank}</span>
              <Avatar avatar={e.avatar} name={e.name} size={24} />
              <span className="lb-name">
                {e.name}
                {user && user.id === e.userId && <span className="lb-you"> (you)</span>}
              </span>
              <span className="lb-points" key={e.points}>{e.points}</span>
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}
