// Same rules as the backend (SignupRequest.java), checked early so the fan sees
// the problem before we call the server. The server still checks again (never trust the browser).

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const NICKNAME = /^[A-Za-z0-9_]+$/;

export function validateLogin({ email, password }) {
  const errors = {};
  if (!email.trim()) errors.email = 'Enter your email';
  if (!password) errors.password = 'Enter your password';
  return errors;
}

export function validateSignup({ name, email, password, nickname }) {
  const errors = {};
  if (!name.trim()) errors.name = 'Enter your name';
  else if (name.length > 100) errors.name = 'Name is too long';

  if (!email.trim()) errors.email = 'Enter your email';
  else if (!EMAIL.test(email.trim())) errors.email = 'This does not look like an email';

  if (password.length < 6) errors.password = 'At least 6 characters';
  else if (password.length > 72) errors.password = 'At most 72 characters';

  const nick = nickname.trim();
  if (nick) {
    if (nick.length < 3 || nick.length > 20) errors.nickname = '3 to 20 characters';
    else if (!NICKNAME.test(nick)) errors.nickname = 'Only letters, numbers and _';
  }
  return errors;
}
