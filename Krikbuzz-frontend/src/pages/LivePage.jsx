import { useState } from 'react';
import Scoreboard from '../components/Scoreboard';
import BallList, { ThisOver } from '../components/BallList';
import PredictPanel from '../components/PredictPanel';
import Leaderboard from '../components/Leaderboard';
import ChatPanel from '../components/ChatPanel';
import AskPanel from '../components/AskPanel';
import { useLiveMatch } from '../useLiveMatch';
import { timeText } from '../utils/offline';

const MATCH_ID = 'demo';

const TABS = [
  { id: 'live', label: 'Live' },
  { id: 'predict', label: 'Predict' },
  { id: 'chat', label: 'Chat' },
  { id: 'ask', label: 'Ask' },
];

// The live match screen. Anyone can watch, logged in or guest.
// Phone: scoreboard on top, then a tab bar that sticks to the top while scrolling.
// Laptop: scoreboard on the left (stays in place), tabs and their content on the right.
export default function LivePage({ user, onSignOut, onSignIn }) {
  const { match, score, balls, status, savedAt, lastResult, leaderboard, boardVersion, chat, addChat, commentary, retry } = useLiveMatch(MATCH_ID);
  const [tab, setTab] = useState('live');
  // Laptop only: the right side shows "Predict & chat", the full leaderboard, or Ask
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
        {/* Offline (bonus): say clearly that this is the last saved score, not live */}
        {status === 'offline' && (
          <div className="offline-bar" role="status">
            <span>
              {savedAt
                ? `You're offline. Showing the last score from ${timeText(savedAt)}.`
                : "You're offline. The score will update when the internet is back."}
            </span>
            {savedAt && <button type="button" className="offline-retry" onClick={retry}>Try again</button>}
          </div>
        )}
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
          <BallList balls={balls} commentary={commentary} />
        </div>

        <div className={`panel panel-side${tab !== 'live' ? ' is-active' : ''}`} data-desk={deskView}>
          <div className="tabs desk-switch tabs-slide" style={{ '--n': 3, '--i': ['play', 'board', 'ask'].indexOf(deskView) }} role="tablist" aria-label="Side panel">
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
            <button
              type="button"
              role="tab"
              aria-selected={deskView === 'ask'}
              className={deskView === 'ask' ? 'tab active' : 'tab'}
              onClick={() => setDeskView('ask')}
            >
              Ask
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
            <Leaderboard entries={leaderboard} user={user} matchId={MATCH_ID} boardVersion={boardVersion} />
          </div>
          <div className={tab === 'chat' ? 'side-item is-active' : 'side-item'} role="tabpanel" aria-labelledby="tab-chat">
            <ChatPanel matchId={MATCH_ID} messages={chat} user={user} onSignIn={onSignIn} onSent={addChat} />
          </div>
          <div className={tab === 'ask' ? 'side-item side-ask is-active' : 'side-item side-ask'} role="tabpanel" aria-labelledby="tab-ask">
            <AskPanel matchId={MATCH_ID} />
          </div>
        </div>
      </div>

      <footer className="live-footer">
        Krikbuzz Live · India vs Australia is a simulated match: a new ball every 2.5 seconds.
      </footer>
    </div>
  );
}
