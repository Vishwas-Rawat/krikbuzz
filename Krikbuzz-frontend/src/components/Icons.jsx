// SVG drawings used in the app. aria-hidden: decoration only, the text next to them says what they mean.

export function CricketBall({ size = 24 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="12" r="11" fill="#C0262D" />
      <circle cx="9" cy="8" r="5" fill="#fff" opacity=".14" />
      <path
        d="M7 2.6C10.2 7 10.2 17 7 21.4M17 2.6C13.8 7 13.8 17 17 21.4"
        fill="none" stroke="#F6E7C1" strokeWidth="1.1" strokeDasharray="1.4 1.3"
      />
    </svg>
  );
}

const line = { fill: 'none', stroke: 'currentColor', strokeWidth: 1.8, strokeLinecap: 'round', strokeLinejoin: 'round' };

// One drawing per avatar key. Keys must match AvatarOptions.java in the backend.
const AVATAR_DRAWINGS = {
  bat: (
    <g fill="currentColor" transform="rotate(35 12 12)">
      <rect x="10.6" y="1" width="2.8" height="7" rx="1.2" />
      <rect x="8.8" y="8" width="6.4" height="15" rx="2.6" />
    </g>
  ),
  ball: <CricketBall size={24} />,
  helmet: (
    <g {...line}>
      <path d="M4 14a8 8 0 0 1 16 0v1H4z" fill="currentColor" stroke="none" />
      <path d="M6 15v4h12v-4M9 15v4M12 15v4M15 15v4" />
    </g>
  ),
  stumps: (
    <g fill="currentColor">
      <rect x="5" y="6" width="2.4" height="16" rx="1" />
      <rect x="10.8" y="6" width="2.4" height="16" rx="1" />
      <rect x="16.6" y="6" width="2.4" height="16" rx="1" />
      <rect x="4.5" y="3" width="7" height="1.8" rx=".9" />
      <rect x="12.5" y="3" width="7" height="1.8" rx=".9" />
    </g>
  ),
  gloves: (
    <path
      {...line}
      d="M8 21v-6l-2.5-3a1.4 1.4 0 0 1 2-2L9 11.5V5.5a1.3 1.3 0 0 1 2.6 0V11V4.3a1.3 1.3 0 0 1 2.6 0V11V5.5a1.3 1.3 0 0 1 2.6 0V12V8a1.3 1.3 0 0 1 2.6 0v6a7 7 0 0 1-7 7z"
    />
  ),
  trophy: (
    <g {...line}>
      <path d="M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0V4Z" />
      <path d="M7 6H4a3 3 0 0 0 3 4M17 6h3a3 3 0 0 1-3 4" />
    </g>
  ),
  cap: (
    <g>
      <path d="M4 15a8 7.5 0 0 1 16 0z" fill="currentColor" />
      <path d="M2 15.5h14" {...line} strokeWidth="2.6" />
      <circle cx="12" cy="7.6" r="1" fill="currentColor" />
    </g>
  ),
  pads: (
    <g {...line}>
      <rect x="4" y="3" width="6.5" height="18" rx="2.5" />
      <rect x="13.5" y="3" width="6.5" height="18" rx="2.5" />
      <path d="M4 8h6.5M4 13h6.5M13.5 8H20M13.5 13H20" />
    </g>
  ),
};

export const AVATAR_KEYS = Object.keys(AVATAR_DRAWINGS);

// Shows a fan's avatar. If they did not pick one, shows their first letter.
export function Avatar({ avatar, name = '?', size = 44 }) {
  const drawing = AVATAR_DRAWINGS[avatar];
  return (
    <span className={`avatar avatar-${avatar || 'none'}`} style={{ width: size, height: size }} aria-hidden="true">
      {drawing ? (
        <svg width={size * 0.56} height={size * 0.56} viewBox="0 0 24 24">{drawing}</svg>
      ) : (
        <span style={{ fontSize: size * 0.42 }}>{name.trim().charAt(0).toUpperCase()}</span>
      )}
    </span>
  );
}
