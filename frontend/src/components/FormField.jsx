/**
 * Label + input + validation message. Pass `as="select"` or `as="textarea"` for other controls.
 * The error text is linked to the input with aria-describedby for screen readers.
 */
export default function FormField({ label, name, error, hint, required, as = 'input', children, className = '', ...props }) {
  const id = props.id || `field-${name}`;
  const describedBy = error ? `${id}-error` : hint ? `${id}-hint` : undefined;
  const Control = as;
  return (
    <div className={`form-field ${error ? 'has-error' : ''} ${className}`}>
      <label htmlFor={id}>
        {label}
        {required && <span className="required" aria-hidden="true"> *</span>}
      </label>
      <Control id={id} name={name} aria-invalid={Boolean(error)} aria-describedby={describedBy} {...props}>
        {children}
      </Control>
      {error ? (
        <span id={`${id}-error`} className="field-error">
          {error}
        </span>
      ) : (
        hint && (
          <span id={`${id}-hint`} className="field-hint">
            {hint}
          </span>
        )
      )}
    </div>
  );
}
