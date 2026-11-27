/** Shown when data failed to load, with a working retry button. */
export default function ErrorState({ message, onRetry }) {
  return (
    <div className="alert alert-danger error-state" role="alert">
      <span>{message}</span>
      {onRetry && (
        <button type="button" className="btn btn-outline btn-sm" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  );
}
