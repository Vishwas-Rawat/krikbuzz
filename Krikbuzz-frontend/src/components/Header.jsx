import { Avatar, CricketBall } from './Icons';

// Green top bar with the logo.
// Phone: shows the fan's avatar when signed in.
// Laptop: also shows the name and a Log out button, or a Log in button for a guest.
export default function Header({ user, onSignOut, onSignIn }) {
  return (
    <header className="header">
      <div className="logo">
        <CricketBall size={30} />
        <span className="logo-text">
          KRIKBUZZ <span className="logo-live">LIVE</span>
        </span>
      </div>

      <div className="header-right">
        {user && (
          <>
            <span className="header-name">{user.displayName}</span>
            <Avatar avatar={user.avatar} name={user.displayName} size={44} />
            {onSignOut && <button className="header-btn" onClick={onSignOut}>Log out</button>}
          </>
        )}
        {!user && onSignIn && (
          <button className="header-btn" onClick={onSignIn}>Log in</button>
        )}
      </div>
    </header>
  );
}
