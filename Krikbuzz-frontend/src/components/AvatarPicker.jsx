import { AVATAR_KEYS, Avatar } from './Icons';

// 8 avatar buttons. Works like radio buttons: pick one, or tap it again to clear.
export default function AvatarPicker({ value, onChange }) {
  return (
    <fieldset className="avatar-picker">
      <legend>
        Pick an avatar <span className="muted">(optional)</span>
      </legend>
      <div className="avatar-grid" role="radiogroup">
        {AVATAR_KEYS.map((key) => (
          <button
            type="button"
            key={key}
            role="radio"
            aria-checked={value === key}
            aria-label={key}
            className={value === key ? 'avatar-option selected' : 'avatar-option'}
            onClick={() => onChange(value === key ? '' : key)}
          >
            <Avatar avatar={key} size={48} />
            <span className="avatar-name">{key}</span>
          </button>
        ))}
      </div>
    </fieldset>
  );
}
