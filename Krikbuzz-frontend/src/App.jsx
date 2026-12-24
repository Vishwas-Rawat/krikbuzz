import Header from './components/Header';
import AuthPage from './pages/AuthPage';
import LivePage from './pages/LivePage';
import { useAuth } from './useAuth';

// Decides which screen to show, based on the login status.
export default function App() {
  const { user, status, signIn, signOut, continueAsGuest } = useAuth();

  return (
    // The live screen uses a wider page on a laptop; login stays a narrow card
    <div className={status === 'signedIn' || status === 'guest' ? 'app app-wide' : 'app'}>
      <Header
        user={user}
        onSignOut={status === 'signedIn' ? signOut : null}
        onSignIn={status === 'guest' ? signOut : null}
      />
      <main className="content">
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
