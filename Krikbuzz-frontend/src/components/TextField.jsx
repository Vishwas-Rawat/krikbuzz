// A labelled input with an error line under it.
// The label is linked to the input (htmlFor/id), so screen readers read it, and
// aria-invalid + aria-describedby make them read the error too.
export default function TextField({ id, label, hint, error, ...inputProps }) {
  const describedBy = error ? `${id}-error` : hint ? `${id}-hint` : undefined;
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input id={id} aria-invalid={error ? 'true' : undefined} aria-describedby={describedBy} {...inputProps} />
      {error ? (
        <span id={`${id}-error`} className="field-error">{error}</span>
      ) : (
        hint && <span id={`${id}-hint`} className="field-hint">{hint}</span>
      )}
    </div>
  );
}
