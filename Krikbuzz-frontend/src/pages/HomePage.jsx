import { Avatar } from '../components/Icons';

// After login: shows who you are. The Live match screen will replace this later.
export default function HomePage({ user, onSignOut, onSignIn }) {
  if (!user) {
    return (
      <div className="card home-card">
        <h1>Watching as a guest</h1>
        <p className="muted">You can follow the match. Log in to make predictions and chat with fans.</p>
        <button className="btn btn-primary" onClick={onSignIn}>Log in or sign up</button>
      </div>
    );
  }

  return (
    <div className="card home-card">
      <Avatar avatar={user.avatar} name={user.displayName} size={88} />
      <h1>Hi, {user.displayName}!</h1>
      <span className={`role role-${user.role}`}>{user.role === 'admin' ? 'Admin' : 'Fan'}</span>
      <dl className="details">
        <div><dt>Name</dt><dd>{user.name}</dd></div>
        <div><dt>Email</dt><dd>{user.email}</dd></div>
        <div><dt>Nickname</dt><dd>{user.nickname || '—'}</dd></div>
      </dl>
      <p className="muted small">The live match screen is coming in the next feature.</p>
      <button className="btn btn-outline" onClick={onSignOut}>Log out</button>
    </div>
  );
}
