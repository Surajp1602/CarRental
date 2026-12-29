/** An error with an optional retry. role="alert" makes screen readers announce it straight away. */
export function ErrorNotice({ message, onRetry }) {
  if (!message) return null;
  return (
    <div className="notice notice-error" role="alert">
      <p>{message}</p>
      {onRetry && <button type="button" className="button button-small" onClick={onRetry}>Try again</button>}
    </div>
  );
}

export function EmptyNotice({ children }) {
  return <div className="notice">{children}</div>;
}

export function Loading({ children }) {
  return <p className="loading" role="status">{children}</p>;
}
