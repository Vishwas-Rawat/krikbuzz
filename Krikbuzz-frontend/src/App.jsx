import Header from './components/Header';
import AuthPage from './pages/AuthPage';
import HomePage from './pages/HomePage';
import { useAuth } from './useAuth';

// Decides which screen to show, based on the login status.
export default function App() {
  const { user, status, signIn, signOut, continueAsGuest } = useAuth();

  return (
    <div className="app">
      <Header user={user} />
      <main className="content">
        {status === 'checking' && (
          <div className="card loading" role="status">Checking your login…</div>
        )}
        {status === 'signedOut' && <AuthPage onSignedIn={signIn} onGuest={continueAsGuest} />}
        {status === 'signedIn' && <HomePage user={user} onSignOut={signOut} />}
        {status === 'guest' && <HomePage user={null} onSignIn={signOut} />}
      </main>
    </div>
  );
}
