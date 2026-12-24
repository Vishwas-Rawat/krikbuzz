import { useState } from 'react';
import Scoreboard from '../components/Scoreboard';
import BallList, { ThisOver } from '../components/BallList';
import PredictPanel from '../components/PredictPanel';
import Leaderboard from '../components/Leaderboard';
import InfoTip from '../components/InfoTip';
import { useLiveMatch } from '../useLiveMatch';

const MATCH_ID = 'demo';

const TABS = [
  { id: 'live', label: 'Live' },
  { id: 'predict', label: 'Predict' },
  { id: 'chat', label: 'Chat' },
];

// The live match screen. Anyone can watch, logged in or guest.
// Phone: scoreboard on top, then a tab bar that sticks to the top while scrolling.
// Laptop: scoreboard on the left (stays in place), tabs and their content on the right.
export default function LivePage({ user, onSignOut, onSignIn }) {
  const { match, score, balls, status, lastResult, leaderboard, boardVersion, retry } = useLiveMatch(MATCH_ID);
  const [tab, setTab] = useState('live');
  // Laptop only: the right side shows either "Predict & chat" or the full leaderboard
  const [deskView, setDeskView] = useState('play');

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

  return (
    <div className="live">
      <div className="live-side">
        <Scoreboard match={match} score={score} status={status} lastBall={balls[0]} />
        {lastResult && (
          <p className="last-result">
            <span>Last game</span> {lastResult}
          </p>
        )}
      </div>

      <div className="live-main">
        <div className="tab-bar">
          <div className="tabs live-tabs tabs-slide" style={{ '--n': TABS.length, '--i': TABS.findIndex((t) => t.id === tab) }} role="tablist" aria-label="Match sections">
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

        <div className={`panel panel-side${tab !== 'live' ? ' is-active' : ''}`} data-desk={deskView}>
          <div className="tabs desk-switch tabs-slide" style={{ '--n': 2, '--i': deskView === 'board' ? 1 : 0 }} role="tablist" aria-label="Side panel">
            <button
              type="button"
              role="tab"
              aria-selected={deskView === 'play'}
              className={deskView === 'play' ? 'tab active' : 'tab'}
              onClick={() => setDeskView('play')}
            >
              Predict &amp; chat
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={deskView === 'board'}
              className={deskView === 'board' ? 'tab active' : 'tab'}
              onClick={() => setDeskView('board')}
            >
              Leaderboard
            </button>
          </div>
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
              info="Chat live with every fan watching this match. You can send up to 5 messages in 10 seconds."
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
function ComingSoon({ title, text, info, user, onSignIn }) {
  return (
    <section className="card state-card">
      <div className="card-head">
        <p className="section-title">{title}</p>
        {info && <InfoTip label={`About ${title.toLowerCase()}`}>{info}</InfoTip>}
      </div>
      <p className="muted">{text}</p>
      <p className="small muted">Coming soon.</p>
      {!user && (
        <button className="btn btn-primary" onClick={onSignIn}>Log in to take part</button>
      )}
    </section>
  );
}
