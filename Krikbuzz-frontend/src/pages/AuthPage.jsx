import { useState } from 'react';
import TextField from '../components/TextField';
import AvatarPicker from '../components/AvatarPicker';
import { authApi } from '../api/auth';
import { validateLogin, validateSignup } from '../utils/validate';

const EMPTY = { name: '', email: '', password: '', nickname: '', avatar: '' };

// Login and Sign up on one screen, switched by two tabs at the top.
export default function AuthPage({ onSignedIn, onGuest }) {
  const [mode, setMode] = useState('login'); // "login" | "signup"
  const [form, setForm] = useState(EMPTY);
  const [errors, setErrors] = useState({}); // errors under each field
  const [formError, setFormError] = useState(''); // one error for the whole form
  const [busy, setBusy] = useState(false);

  const isSignup = mode === 'signup';

  function switchMode(next) {
    setMode(next);
    setErrors({});
    setFormError('');
  }

  // One change handler for every input: uses the input's "name" to know which value to update.
  function update(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
    setErrors({ ...errors, [e.target.name]: undefined });
  }

  async function submit(e) {
    e.preventDefault(); // stop the browser from reloading the page
    setFormError('');

    // 1. Check in the browser first
    const found = isSignup ? validateSignup(form) : validateLogin(form);
    setErrors(found);
    if (Object.keys(found).length > 0) return;

    // 2. Call the backend
    setBusy(true);
    try {
      const reply = isSignup
        ? await authApi.signup({
            name: form.name.trim(),
            email: form.email.trim(),
            password: form.password,
            nickname: form.nickname.trim() || null,
            avatar: form.avatar || null,
          })
        : await authApi.login({ email: form.email.trim(), password: form.password });
      onSignedIn(reply); // reply = { token, user }
    } catch (err) {
      showServerError(err);
    } finally {
      setBusy(false);
    }
  }

  // 3. Turn the backend's error into a message in the right place
  function showServerError(err) {
    if (err.status === 400 && Object.keys(err.fields).length > 0) {
      setErrors(err.fields); // { email: "...", password: "..." }
    } else if (err.status === 409) {
      // 409 = already taken. The message tells us which one.
      const field = err.message.toLowerCase().includes('nickname') ? 'nickname' : 'email';
      setErrors({ [field]: err.message });
    } else {
      // 401 "Invalid email or password", 0 "Cannot reach the server", anything else
      setFormError(err.message);
    }
  }

  return (
    <div className="auth">
      <div className="auth-hero">
        <span className="auth-kicker">
          <span className="auth-dot" aria-hidden="true" /> Live now · India vs Australia
        </span>
        <h1>{isSignup ? <>Join the <span>crowd</span></> : <>Back to the <span>stands</span></>}</h1>
        <p>Every ball as it happens. Guess the next over, climb the leaderboard, talk with fans.</p>

        <ul className="auth-perks">
          <li><span className="perk-chip chip-four">4</span>Ball by ball, live</li>
          <li><span className="perk-chip chip-six">+10</span>Predict the over</li>
          <li><span className="perk-chip chip-wicket">#1</span>Top the leaderboard</li>
        </ul>

        <Stadium />
      </div>

      <div className="card auth-card">
        <div className="tabs tabs-slide" style={{ '--n': 2, '--i': isSignup ? 1 : 0 }} role="tablist" aria-label="Login or sign up">
          <button type="button" role="tab" aria-selected={!isSignup} className={!isSignup ? 'tab active' : 'tab'} onClick={() => switchMode('login')}>
            Log in
          </button>
          <button type="button" role="tab" aria-selected={isSignup} className={isSignup ? 'tab active' : 'tab'} onClick={() => switchMode('signup')}>
            Sign up
          </button>
        </div>

        {/* noValidate: we show our own friendly messages instead of the browser's */}
        {/* key={mode}: a new form for each tab, so its fields animate in again */}
        <form key={mode} onSubmit={submit} noValidate className="form form-enter">
          {formError && (
            <div className="alert" role="alert">{formError}</div>
          )}

          {isSignup && (
            <TextField id="name" name="name" label="Name" autoComplete="name" value={form.name} onChange={update} error={errors.name} />
          )}
          <TextField id="email" name="email" type="email" label="Email" autoComplete="email" inputMode="email" value={form.email} onChange={update} error={errors.email} />
          <TextField
            id="password" name="password" type="password" label="Password"
            autoComplete={isSignup ? 'new-password' : 'current-password'}
            hint={isSignup ? 'At least 6 characters' : undefined}
            value={form.password} onChange={update} error={errors.password}
          />
          {isSignup && (
            <>
              <TextField
                id="nickname" name="nickname" label="Nickname (optional)" autoComplete="nickname"
                hint="Shown in chat and on the leaderboard. Letters, numbers and _"
                value={form.nickname} onChange={update} error={errors.nickname}
              />
              <AvatarPicker value={form.avatar} onChange={(avatar) => setForm({ ...form, avatar })} />
              {errors.avatar && <span className="field-error">{errors.avatar}</span>}
            </>
          )}

          <button type="submit" className="btn btn-primary" disabled={busy}>
            {busy ? (isSignup ? 'Creating account…' : 'Logging in…') : isSignup ? 'Create account' : 'Log in'}
          </button>
        </form>

        <button type="button" className="btn-link" onClick={onGuest}>
          Continue as guest
        </button>
      </div>
    </div>
  );
}

// Laptop only: a small cricket ground drawn in SVG. The ball runs from the bat to the boundary.
function Stadium() {
  return (
    <svg className="stadium" viewBox="0 0 400 260" aria-hidden="true">
      <ellipse cx="200" cy="130" rx="190" ry="120" className="st-ground" />
      <ellipse cx="200" cy="130" rx="150" ry="92" className="st-ring" />
      <ellipse cx="200" cy="130" rx="70" ry="44" className="st-ring st-inner" />
      <rect x="186" y="92" width="28" height="76" rx="3" className="st-pitch" />
      <line x1="190" y1="98" x2="210" y2="98" className="st-crease" />
      <line x1="190" y1="162" x2="210" y2="162" className="st-crease" />
      <g className="st-stumps">
        <rect x="196" y="93" width="2" height="6" /><rect x="199" y="93" width="2" height="6" /><rect x="202" y="93" width="2" height="6" />
        <rect x="196" y="161" width="2" height="6" /><rect x="199" y="161" width="2" height="6" /><rect x="202" y="161" width="2" height="6" />
      </g>
      <path id="shot" d="M200 160 Q 300 150 350 72" className="st-path" />
      <circle r="5" className="st-ball">
        <animateMotion dur="2.6s" repeatCount="indefinite" keyPoints="0;1" keyTimes="0;1" calcMode="spline" keySplines="0.2 0.7 0.4 1">
          <mpath href="#shot" />
        </animateMotion>
      </circle>
      <text x="394" y="34" textAnchor="end" className="st-four">FOUR!</text>
    </svg>
  );
}
