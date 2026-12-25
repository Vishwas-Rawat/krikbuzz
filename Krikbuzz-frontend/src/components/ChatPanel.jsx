import { useEffect, useRef, useState } from 'react';
import { Avatar } from './Icons';
import InfoTip from './InfoTip';
import { chatApi } from '../api/chat';

const MAX_LENGTH = 300; // same limit as the backend (ChatRequest)

// Fan chat (rule M5). Everyone can read. Logged-in fans can send.
// New messages come in on the WebSocket (useLiveMatch), so this list updates by itself.
export default function ChatPanel({ matchId, messages, user, onSignIn, onSent }) {
  const [text, setText] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const listRef = useRef(null);
  const nearBottom = useRef(true); // only auto-scroll if the fan is already at the bottom

  // A new message arrived: scroll down, unless the fan scrolled up to read older ones
  useEffect(() => {
    const list = listRef.current;
    if (list && nearBottom.current) list.scrollTop = list.scrollHeight;
  }, [messages.length]);

  function onScroll() {
    const list = listRef.current;
    nearBottom.current = list.scrollHeight - list.scrollTop - list.clientHeight < 40;
  }

  async function send(e) {
    e.preventDefault();
    const clean = text.trim();
    if (!clean || busy) return;
    setBusy(true);
    setError('');
    try {
      const saved = await chatApi.send(matchId, clean);
      onSent(saved); // show it at once; the WebSocket copy is skipped (same id)
      setText('');
      nearBottom.current = true;
    } catch (err) {
      // 429 = too fast, 422 = blocked, others: show the server's message
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="card chat" aria-label="Fan chat">
      <div className="card-head">
        <p className="section-title">Fan chat</p>
        <InfoTip label="About fan chat">
          Chat live with every fan watching this match. You can send up to 5 messages in 10 seconds.
          Abusive messages are blocked.
        </InfoTip>
      </div>

      <ol className="chat-list" ref={listRef} onScroll={onScroll} aria-live="polite" aria-label="Messages">
        {messages.length === 0 && <li className="chat-empty muted">No messages yet. Say hi!</li>}
        {messages.map((m) => {
          const mine = user && user.id === m.userId;
          return (
            <li key={m.id} className={mine ? 'chat-msg mine' : 'chat-msg'}>
              <Avatar avatar={m.avatar} name={m.name} size={28} />
              <div className="chat-bubble">
                <p className="chat-meta">
                  <span className="chat-name">{mine ? 'You' : m.name}</span>
                  <time dateTime={m.createdAt}>{timeOf(m.createdAt)}</time>
                </p>
                <p className="chat-text">{m.text}</p>
              </div>
            </li>
          );
        })}
      </ol>

      {user ? (
        <form className="chat-form" onSubmit={send}>
          <label htmlFor="chat-input" className="sr-only">Message</label>
          <input
            id="chat-input"
            value={text}
            onChange={(e) => { setText(e.target.value); setError(''); }}
            maxLength={MAX_LENGTH}
            placeholder="Say something about the match…"
            autoComplete="off"
            aria-invalid={error ? 'true' : undefined}
            aria-describedby={error ? 'chat-count chat-error' : 'chat-count'}
          />
          <button type="submit" className="btn btn-primary chat-send" disabled={busy || !text.trim()}>
            {busy ? '…' : 'Send'}
          </button>
          {/* Live count, e.g. "120/300". The box stops at 300, same as the backend limit. */}
          <p
            id="chat-count"
            className={text.length >= MAX_LENGTH - 30 ? 'chat-count near' : 'chat-count'}
            aria-live="polite"
          >
            {text.length}/{MAX_LENGTH}
          </p>
          {error && <p id="chat-error" className="field-error chat-error" role="alert">{error}</p>}
        </form>
      ) : (
        <button className="btn btn-primary" onClick={onSignIn}>Log in to chat</button>
      )}
    </section>
  );
}

// "2026-12-24T09:41:05Z" -> "3:11 PM" in the fan's own time
function timeOf(iso) {
  return new Date(iso).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
}
