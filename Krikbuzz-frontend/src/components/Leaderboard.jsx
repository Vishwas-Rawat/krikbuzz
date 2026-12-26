import { useEffect, useState } from 'react';
import { predictionsApi } from '../api/predictions';
import { Avatar } from './Icons';
import InfoTip from './InfoTip';

// Live leaderboard: the server pushes a new one after every scored over.
// A fan below the top 20 also sees their own row at the bottom, with their real rank.
export default function Leaderboard({ entries, user, matchId, boardVersion }) {
  const [myRow, setMyRow] = useState(null);
  const inTop = !!user && entries.some((e) => e.userId === user.id);

  // Not in the top 20? Ask the server for my rank, and again after every scored over
  useEffect(() => {
    if (!user || inTop || !matchId) {
      setMyRow(null);
      return;
    }
    let stopped = false;
    predictionsApi
      .myRank(matchId)
      .then((r) => { if (!stopped) setMyRow(r.me); })
      .catch(() => {}); // nice to have: the top 20 still shows
    return () => { stopped = true; };
  }, [user, inTop, matchId, boardVersion]);

  return (
    <section className="card leaderboard" aria-label="Leaderboard">
      <div className="card-head">
        <p className="section-title">Leaderboard</p>
        <InfoTip label="About the leaderboard">
          Top 20 fans by points in this match. If you are lower, your own rank shows at the bottom. It updates by itself after every over.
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
          {myRow && !inTop && (
            <>
              <li className="lb-gap" aria-hidden="true">&middot; &middot; &middot;</li>
              <li className="me lb-mine" aria-label={`Your rank: ${myRow.rank}, ${myRow.points} points`}>
                <span className="lb-rank">{myRow.rank}</span>
                <Avatar avatar={myRow.avatar} name={myRow.name} size={24} />
                <span className="lb-name">
                  {myRow.name}
                  <span className="lb-you"> (you)</span>
                </span>
                <span className="lb-points" key={myRow.points}>{myRow.points}</span>
              </li>
            </>
          )}
        </ol>
      )}
    </section>
  );
}
