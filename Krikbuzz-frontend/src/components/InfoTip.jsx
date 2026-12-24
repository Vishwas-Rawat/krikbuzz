import { useId } from 'react';

// A small "i" next to a card title. Hover on a laptop, tap on a phone, and the help text shows.
export default function InfoTip({ label, children }) {
  const id = useId();
  return (
    <span className="info">
      <button type="button" className="info-btn" aria-label={label} aria-describedby={id}>
        i
      </button>
      <span id={id} role="tooltip" className="info-tip">
        {children}
      </span>
    </span>
  );
}
