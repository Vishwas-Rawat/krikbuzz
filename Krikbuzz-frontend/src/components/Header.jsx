import { useState } from 'react';
import { Avatar, CricketBall } from './Icons';

// Green top bar with the logo.
// Phone: the avatar is a button; tapping it opens a small menu with Log out.
// Laptop: shows the name, the avatar and a Log out button. A guest gets a Log in button.
export default function Header({ user, onSignOut, onSignIn }) {
  const [menuOpen, setMenuOpen] = useState(false);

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
            <span className="avatar-menu">
              <button
                type="button"
                className="avatar-btn"
                aria-label="Account menu"
                aria-expanded={menuOpen}
                onClick={() => setMenuOpen(!menuOpen)}
              >
                <Avatar avatar={user.avatar} name={user.displayName} size={44} />
              </button>
              {menuOpen && (
                <span className="menu">
                  <span className="menu-name">Signed in as <strong>{user.displayName}</strong></span>
                  {onSignOut && (
                    <button type="button" className="menu-item" onClick={() => { setMenuOpen(false); onSignOut(); }}>
                      Log out
                    </button>
                  )}
                </span>
              )}
            </span>
            {onSignOut && <button className="header-btn header-logout" onClick={onSignOut}>Log out</button>}
          </>
        )}
        {!user && onSignIn && (
          <button className="header-btn" onClick={onSignIn}>Log in</button>
        )}
      </div>
    </header>
  );
}
