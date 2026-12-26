import { useEffect, useState } from 'react';
import { authApi } from './api/auth';
import { tokenStore } from './api/client';

const USER_KEY = 'krikbuzz_user';
const savedUser = () => {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY));
  } catch {
    return null;
  }
};

// Holds "who is logged in" for the whole app.
// status: "checking" (first load, token found) -> "signedIn" | "signedOut" | "guest"
// The user is also kept in the browser, so with no internet the app still opens as that user.
export function useAuth() {
  const [user, setUser] = useState(null);
  const [status, setStatus] = useState(tokenStore.get() ? 'checking' : 'signedOut');

  // On page load: if we saved a token before, ask the backend who it belongs to.
  useEffect(() => {
    if (!tokenStore.get()) return;
    authApi
      .me()
      .then((me) => {
        localStorage.setItem(USER_KEY, JSON.stringify(me));
        setUser(me);
        setStatus('signedIn');
      })
      .catch((err) => {
        // No internet or server asleep (status 0): don't log out, open with the saved user
        const saved = savedUser();
        if (err.status === 0 && saved) {
          setUser(saved);
          setStatus('signedIn');
          return;
        }
        if (err.status === 0) {
          setStatus('guest');
          return;
        }
        // Token expired or fake -> forget it and show the login screen.
        tokenStore.clear();
        localStorage.removeItem(USER_KEY);
        setStatus('signedOut');
      });
  }, []);

  // Called after a successful login or signup with the { token, user } reply.
  function signIn({ token, user: u }) {
    tokenStore.set(token);
    localStorage.setItem(USER_KEY, JSON.stringify(u));
    setUser(u);
    setStatus('signedIn');
  }

  function signOut() {
    tokenStore.clear();
    localStorage.removeItem(USER_KEY);
    setUser(null);
    setStatus('signedOut');
  }

  return { user, status, signIn, signOut, continueAsGuest: () => setStatus('guest') };
}
