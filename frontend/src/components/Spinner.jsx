/** Loading indicator, reused by every page while data is loading. */
export default function Spinner({ label = 'Loading...', fullPage = false }) {
  return (
    <div className={`spinner-wrap ${fullPage ? 'spinner-full' : ''}`} role="status" aria-live="polite">
      <span className="spinner" aria-hidden="true" />
      <span className="spinner-label">{label}</span>
    </div>
  );
}
