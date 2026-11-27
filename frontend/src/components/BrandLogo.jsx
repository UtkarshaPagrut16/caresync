/** CareSync wordmark with a simple medical-cross mark (original design). */
export default function BrandLogo() {
  return (
    <div className="brand">
      <svg className="brand-mark" viewBox="0 0 32 32" aria-hidden="true">
        <rect width="32" height="32" rx="9" fill="var(--color-primary)" />
        <path d="M13 8h6v5h5v6h-5v5h-6v-5H8v-6h5z" fill="#fff" />
      </svg>
      <span className="brand-name">
        Care<span>Sync</span>
      </span>
    </div>
  );
}
