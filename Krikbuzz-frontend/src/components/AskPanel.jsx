import { useState } from 'react';
import InfoTip from './InfoTip';
import { aiApi } from '../api/ai';

const SUGGESTIONS = ['Who is the top scorer?', "What's the score?", 'Who has the most wickets?', 'How many runs are needed?'];
const MAX_LENGTH = 300; // same as the backend (AskRequest)

// "Ask the match" (rule M6b). Anyone can ask, no login needed.
// Answers come only from this match's stored data; the server refuses anything else.
export default function AskPanel({ matchId }) {
  const [question, setQuestion] = useState('');
  const [items, setItems] = useState([]); // [{ q, a }] newest first, only on this page
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function ask(text) {
    const q = text.trim();
    if (!q || busy) return;
    setBusy(true);
    setError('');
    try {
      const r = await aiApi.ask(matchId, q);
      setItems((list) => [{ q, a: r.answer }, ...list].slice(0, 10));
      setQuestion('');
    } catch (err) {
      setError(err.message); // e.g. 429 "Slow down..."
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="card ask" aria-label="Ask the match">
      <div className="card-head">
        <p className="section-title">Ask the match</p>
        <InfoTip label="About Ask the match">
          Ask about this game: score, top scorer, wickets, the chase. Answers come only from the
          match data. If the data doesn't have it, it says so.
        </InfoTip>
      </div>

      <div className="ask-chips">
        {SUGGESTIONS.map((s) => (
          <button key={s} type="button" className="ask-chip" disabled={busy} onClick={() => ask(s)}>
            {s}
          </button>
        ))}
      </div>

      <form className="chat-form" onSubmit={(e) => { e.preventDefault(); ask(question); }}>
        <label htmlFor="ask-input" className="sr-only">Your question</label>
        <input
          id="ask-input"
          value={question}
          onChange={(e) => { setQuestion(e.target.value); setError(''); }}
          maxLength={MAX_LENGTH}
          placeholder="Ask anything about this match…"
          autoComplete="off"
          aria-invalid={error ? 'true' : undefined}
          aria-describedby={error ? 'ask-error' : undefined}
        />
        <button type="submit" className="btn btn-primary chat-send" disabled={busy || !question.trim()}>
          {busy ? '…' : 'Ask'}
        </button>
        {error && <p id="ask-error" className="field-error chat-error" role="alert">{error}</p>}
      </form>

      <ol className="ask-list" aria-live="polite">
        {busy && <li className="ask-item thinking">Checking the match data…</li>}
        {items.length === 0 && !busy && (
          <li className="ask-empty muted">Pick a question above or type your own.</li>
        )}
        {items.map((it, i) => (
          <li key={items.length - i} className="ask-item">
            <p className="ask-q">{it.q}</p>
            <p className="ask-a">{it.a}</p>
          </li>
        ))}
      </ol>
    </section>
  );
}
