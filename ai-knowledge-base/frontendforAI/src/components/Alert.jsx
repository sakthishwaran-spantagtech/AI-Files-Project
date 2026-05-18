export default function Alert({ kind = 'error', children, onClose }) {
  if (!children) return null;
  return (
    <div className={`alert alert-${kind}`}>
      <div className="row">
        <div className="spacer">{children}</div>
        {onClose && (
          <button className="btn-ghost btn" onClick={onClose} style={{ padding: '4px 10px', fontSize: 11 }}>
            Dismiss
          </button>
        )}
      </div>
    </div>
  );
}
