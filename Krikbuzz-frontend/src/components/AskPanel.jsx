import { useEffect, useRef, useState } from 'react';
import InfoTip from './InfoTip';
import { aiApi } from '../api/ai';

const SUGGESTIONS = ['Who is the top scorer?', "What's the score?", 'Who has the most wickets?', 'How many runs are needed?'];
const MAX_LENGTH = 300; // same as the backend (AskRequest)

// Voice (bonus): the browser's own speech recognition. Chrome, Edge and Safari have it; Firefox doesn't,
// so there the mic button is simply not shown. Nothing is sent to our server except the text.
const SpeechRecognition = typeof window !== 'undefined' ? window.SpeechRecognition || window.webkitSpeechRecognition : null;

// What the browser's error codes mean, in plain words
const VOICE_ERRORS = {
  'not-allowed': 'Microphone permission is off. Allow it in the browser to ask by voice.',
  'service-not-allowed': 'Microphone permission is off. Allow it in the browser to ask by voice.',
  'no-speech': "Didn't hear anything. Tap the mic and try again.",
  'audio-capture': 'No microphone found.',
  network: 'Voice needs an internet connection.',
};

// Reads the answer aloud (only for questions asked by voice)
function speak(text) {
  if (!window.speechSynthesis) return;
  try {
    window.speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = 'en-IN';
    window.speechSynthesis.speak(u);
  } catch {
    // Reading aloud is extra: if it fails, the answer is still on screen
  }
}

// "Ask the match" (rule M6b). Anyone can ask, no login needed.
// Answers come only from this match's stored data; the server refuses anything else.
export default function AskPanel({ matchId }) {
  const [question, setQuestion] = useState('');
  const [items, setItems] = useState([]); // [{ q, a }] newest first, only on this page
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [listening, setListening] = useState(false);
  const recRef = useRef(null);

  // Leaving the page: stop the mic and any answer being read out
  useEffect(() => () => {
    recRef.current?.abort();
    window.speechSynthesis?.cancel();
  }, []);

  async function ask(text, byVoice = false) {
    const q = text.trim();
    if (!q || busy) return;
    setBusy(true);
    setError('');
    try {
      const r = await aiApi.ask(matchId, q);
      setItems((list) => [{ q, a: r.answer, byVoice }, ...list].slice(0, 10));
      setQuestion('');
      if (byVoice) speak(r.answer);
    } catch (err) {
      setError(err.message); // e.g. 429 "Slow down..."
    } finally {
      setBusy(false);
    }
  }

  // Tap the mic: listen once, show the words in the box as they come, then ask when the fan stops
  function toggleVoice() {
    if (listening) {
      recRef.current?.stop();
      return;
    }
    setError('');
    const rec = new SpeechRecognition();
    rec.lang = 'en-IN';
    rec.interimResults = true;   // show words while speaking
    rec.maxAlternatives = 1;
    rec.onresult = (e) => {
      const said = Array.from(e.results).map((r) => r[0].transcript).join('').slice(0, MAX_LENGTH);
      setQuestion(said);
      if (e.results[e.results.length - 1].isFinal) ask(said, true);
    };
    rec.onerror = (e) => {
      if (e.error !== 'aborted') setError(VOICE_ERRORS[e.error] || 'Voice did not work. Please type your question.');
    };
    rec.onend = () => setListening(false);
    recRef.current = rec;
    rec.start();
    setListening(true);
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
          placeholder={listening ? 'Listening… ask your question' : 'Ask anything about this match…'}
          autoComplete="off"
          aria-invalid={error ? 'true' : undefined}
          aria-describedby={error ? 'ask-error' : undefined}
        />
        {SpeechRecognition && (
          <button
            type="button"
            className={listening ? 'mic-btn listening' : 'mic-btn'}
            onClick={toggleVoice}
            disabled={busy}
            aria-label={listening ? 'Stop listening' : 'Ask by voice'}
            aria-pressed={listening}
            title={listening ? 'Stop listening' : 'Ask by voice'}
          >
            <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true">
              <path fill="currentColor" d="M12 14a3 3 0 0 0 3-3V5a3 3 0 1 0-6 0v6a3 3 0 0 0 3 3Zm5-3a5 5 0 0 1-10 0H5a7 7 0 0 0 6 6.92V21h2v-3.08A7 7 0 0 0 19 11h-2Z" />
            </svg>
          </button>
        )}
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
            <p className="ask-q">
              {it.byVoice && <span className="ask-voice" aria-label="Asked by voice">🎤 </span>}
              {it.q}
            </p>
            <p className="ask-a">{it.a}</p>
          </li>
        ))}
      </ol>
    </section>
  );
}
