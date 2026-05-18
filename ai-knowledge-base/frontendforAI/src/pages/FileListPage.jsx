import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { FileApi } from '../services/api';
import Alert from '../components/Alert';
import Spinner from '../components/Spinner';

export default function FileListPage() {
  const [files, setFiles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState(null);
  const navigate = useNavigate();

  const load = () => {
    setLoading(true);
    FileApi.listFiles()
      .then(r => setFiles(r.data || []))
      .catch(e => setError(e.userMessage))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const remove = async (name) => {
    if (!confirm(`Delete ${name}? This cannot be undone.`)) return;
    try {
      await FileApi.deleteFile(name);
      setSuccess(`Deleted ${name}`);
      load();
    } catch (e) {
      setError(e.userMessage);
    }
  };

  const fmtSize = (b) => {
    if (b < 1024) return `${b} B`;
    if (b < 1024 * 1024) return `${(b / 1024).toFixed(1)} KB`;
    return `${(b / (1024 * 1024)).toFixed(1)} MB`;
  };

  return (
    <>
      <div className="page-head">
        <div className="page-head-left">
          <div className="page-eyebrow">Library</div>
          <h1 className="page-title">Knowledge files.</h1>
          <p className="page-sub">
            Every <code>.txt</code> file in <code>/data/knowledge</code> is indexed at query time. Add, view, or remove sources.
          </p>
        </div>
        <button className="btn btn-primary" onClick={() => navigate('/files/new')}>+ New file</button>
      </div>

      <Alert kind="error" onClose={() => setError(null)}>{error}</Alert>
      <Alert kind="success" onClose={() => setSuccess(null)}>{success}</Alert>

      {loading && <Spinner label="Listing files…" />}

      {!loading && files.length === 0 && (
        <div className="card" style={{ textAlign: 'center', padding: 60 }}>
          <div style={{ fontFamily: 'Fraunces, serif', fontSize: 28, fontStyle: 'italic', color: 'var(--ink-mute)' }}>
            Empty shelf
          </div>
          <p className="muted" style={{ marginTop: 12 }}>Create your first knowledge file to get started.</p>
          <button className="btn btn-primary" onClick={() => navigate('/files/new')} style={{ marginTop: 20 }}>
            Create file
          </button>
        </div>
      )}

      <div className="file-grid">
        {files.map(f => (
          <div className="file-card" key={f.name}>
            <div className="file-icon">.txt</div>
            <div className="file-name">{f.name}</div>
            <div className="file-meta">
              <span>{fmtSize(f.sizeBytes)}</span>
              <span>{f.lastModified}</span>
            </div>
            <div className="file-card-actions">
              <button className="btn btn-ghost" onClick={() => navigate(`/files/view/${encodeURIComponent(f.name)}`)}>
                View
              </button>
              <button className="btn btn-ghost" onClick={() => navigate(`/files/edit?file=${encodeURIComponent(f.name)}`)}>
                Append
              </button>
              <div className="spacer" />
              <button className="btn btn-danger" onClick={() => remove(f.name)}>Delete</button>
            </div>
          </div>
        ))}
      </div>
    </>
  );
}
