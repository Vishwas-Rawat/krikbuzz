import Header from './components/Header';
import AuthPage from './pages/AuthPage';
import LivePage from './pages/LivePage';
import { useAuth } from './useAuth';

// Decides which screen to show, based on the login status.
export default function App() {
  const { user, status, signIn, signOut, continueAsGuest } = useAuth();

  return (
    // Laptop: the live screen uses the full width; login is a two-column page
    <div className={status === 'signedIn' || status === 'guest' ? 'app app-wide' : 'app app-auth'}>
      <Header
        user={user}
        onSignOut={status === 'signedIn' ? signOut : null}
        onSignIn={status === 'guest' ? signOut : null}
      />
      {/* key={status}: when the screen changes (login → live), the new one fades in */}
      <main className="content page-enter" key={status}>
        {status === 'checking' && (
          <div className="card loading" role="status">Checking your login…</div>
        )}
        {status === 'signedOut' && <AuthPage onSignedIn={signIn} onGuest={continueAsGuest} />}
        {status === 'signedIn' && <LivePage user={user} onSignOut={signOut} />}
        {status === 'guest' && <LivePage user={null} onSignIn={signOut} />}
      </main>
    </div>
  );
}
