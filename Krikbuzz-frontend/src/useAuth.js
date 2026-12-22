import { useEffect, useState } from 'react';
import { authApi } from './api/auth';
import { tokenStore } from './api/client';

// Holds "who is logged in" for the whole app.
// status: "checking" (first load, token found) -> "signedIn" | "signedOut" | "guest"
export function useAuth() {
  const [user, setUser] = useState(null);
  const [status, setStatus] = useState(tokenStore.get() ? 'checking' : 'signedOut');

  // On page load: if we saved a token before, ask the backend who it belongs to.
  useEffect(() => {
    if (!tokenStore.get()) return;
    authApi
      .me()
      .then((me) => {
        setUser(me);
        setStatus('signedIn');
      })
      .catch(() => {
        // Token expired or fake -> forget it and show the login screen.
        tokenStore.clear();
        setStatus('signedOut');
      });
  }, []);

  // Called after a successful login or signup with the { token, user } reply.
  function signIn({ token, user: u }) {
    tokenStore.set(token);
    setUser(u);
    setStatus('signedIn');
  }

  function signOut() {
    tokenStore.clear();
    setUser(null);
    setStatus('signedOut');
  }

  return { user, status, signIn, signOut, continueAsGuest: () => setStatus('guest') };
}
