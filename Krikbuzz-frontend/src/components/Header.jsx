import { Avatar, CricketBall } from './Icons';

// Green top bar with the logo. Shows the fan's avatar when they are signed in.
export default function Header({ user }) {
  return (
    <header className="header">
      <div className="logo">
        <CricketBall size={30} />
        <span className="logo-text">
          KRIKBUZZ <span className="logo-live">LIVE</span>
        </span>
      </div>
      {user && <Avatar avatar={user.avatar} name={user.displayName} size={44} />}
    </header>
  );
}
