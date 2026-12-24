import { useState } from 'react';
import Scoreboard from '../components/Scoreboard';
import BallList, { ThisOver } from '../components/BallList';
import PredictPanel from '../components/PredictPanel';
import Leaderboard from '../components/Leaderboard';
import { useLiveMatch } from '../useLiveMatch';

const MATCH_ID = 'demo';

const TABS = [
  { id: 'live', label: 'Live' },
  { id: 'predict', label: 'Predict' },
  { id: 'chat', label: 'Chat' },
];

// "India" -> "IND", for the small score in the tab bar
function short(team) {
  return team.slice(0, 3).toUpperCase();
}

// The live match screen. Anyone can watch, logged in or guest.
// Phone: scoreboard on top, then a tab bar that sticks to the top while scrolling.
// Laptop: scoreboard on the left (stays in place), tabs and their content on the right.
export default function LivePage({ user, onSignOut, onSignIn }) {
  const { match, score, balls, status, lastResult, leaderboard, boardVersion, retry } = useLiveMatch(MATCH_ID);
  const [tab, setTab] = useState('live');

  if (status === 'loading') {
    return <div className="card loading" role="status">Loading the match…</div>;
  }

  if (status === 'error' || !match || !score) {
    return (
      <div className="card state-card" role="alert">
        <p>Could not load the match. Is the server running?</p>
        <button className="btn btn-primary" onClick={retry}>Try again</button>
      </div>
    );
  }

  const batting = score.innings === 1 ? match.teamA : match.teamB;

  return (
    <div className="live">
      <div className="live-side">
        <Scoreboard match={match} score={score} status={status} />
        {lastResult && (
          <p className="last-result">
            <span>Last game</span> {lastResult}
          </p>
        )}
        <AccountRow user={user} onSignOut={onSignOut} onSignIn={onSignIn} />
      </div>

      <div className="live-main">
        <div className="tab-bar">
          {/* small score, so it stays visible on a phone when the big board scrolls away */}
          <span className="tab-score" aria-hidden="true">
            {short(batting)} {score.runs}/{score.wickets} <span>({score.overs})</span>
          </span>
          <div className="tabs live-tabs" role="tablist" aria-label="Match sections">
            {TABS.map((t) => (
              <button
                key={t.id}
                type="button"
                role="tab"
                id={`tab-${t.id}`}
                aria-selected={tab === t.id}
                                className={tab === t.id ? 'tab active' : 'tab'}
                onClick={() => setTab(t.id)}
              >
                {t.label}
              </button>
            ))}
          </div>
        </div>

        {/* Phone: only the chosen tab shows. Laptop: the CSS shows all of them at once. */}
        <div className={`panel panel-live${tab === 'live' ? ' is-active' : ''}`} role="tabpanel" aria-labelledby="tab-live">
          <ThisOver balls={balls} />
          <BallList balls={balls} />
        </div>

        <div className={`panel panel-side${tab !== 'live' ? ' is-active' : ''}`}>
          <div className={tab === 'predict' ? 'side-item side-stack is-active' : 'side-item side-stack'} role="tabpanel" aria-labelledby="tab-predict">
            <PredictPanel
              matchId={MATCH_ID}
              match={match}
              score={score}
              balls={balls}
              user={user}
              onSignIn={onSignIn}
              boardVersion={boardVersion}
            />
            <Leaderboard entries={leaderboard} user={user} />
          </div>
          <div className={tab === 'chat' ? 'side-item is-active' : 'side-item'} role="tabpanel" aria-labelledby="tab-chat">
            <ComingSoon
              title="Fan chat"
              text="Talk with other fans, ball by ball."
              user={user}
              onSignIn={onSignIn}
            />
          </div>
        </div>
      </div>

      <footer className="live-footer">
        Krikbuzz Live · India vs Australia is a simulated match: a new ball every 2.5 seconds.
      </footer>
    </div>
  );
}

// Placeholder until the predictions and chat features are built
function ComingSoon({ title, text, user, onSignIn }) {
  return (
    <section className="card state-card">
      <p className="section-title">{title}</p>
      <p className="muted">{text}</p>
      <p className="small muted">Coming soon.</p>
      {!user && (
        <button className="btn btn-primary" onClick={onSignIn}>Log in to take part</button>
      )}
    </section>
  );
}

function AccountRow({ user, onSignOut, onSignIn }) {
  return (
    <div className="account-row">
      {user ? (
        <>
          <span className="muted small">Signed in as <strong>{user.displayName}</strong></span>
          <button className="btn-link inline" onClick={onSignOut}>Log out</button>
        </>
      ) : (
        <>
          <span className="muted small">Watching as a guest</span>
          <button className="btn-link inline" onClick={onSignIn}>Log in to predict and chat</button>
        </>
      )}
    </div>
  );
}
