import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { FileApi } from '../services/api';
import Alert from '../components/Alert';

export default function AppendContentPage() {
  const [files, setFiles] = useState([]);
  const [selected, setSelected] = useState('');
  const [content, setContent] = useState('');
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState(null);
  const [saving, setSaving] = useState(false);
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  useEffect(() => {
    FileApi.listFiles().then(r => {
      setFiles(r.data || []);
      const fromUrl = searchParams.get('file');
      if (fromUrl) setSelected(fromUrl);
      else if (r.data?.length > 0) setSelected(r.data[0].name);
    }).catch(e => setError(e.userMessage));
  }, [searchParams]);

  const submit = async () => {
    if (!selected) {
      setError('Choose a file first');
      return;
    }
    if (!content.trim()) {
      setError('Content cannot be empty');
      return;
    }
    setSaving(true);
    setError(null);
    setSuccess(null);
    try {
      await FileApi.appendContent(selected, content);
      setSuccess(`Appended to ${selected}`);
      setContent('');
    } catch (e) {
      setError(e.userMessage);
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <div className="page-head">
        <div className="page-head-left">
          <div className="page-eyebrow">Update</div>
          <h1 className="page-title">Append to a file.</h1>
          <p className="page-sub">
            New text is appended on a fresh line so existing knowledge is preserved.
          </p>
        </div>
      </div>

      <div className="card" style={{ maxWidth: 820 }}>
        <Alert kind="error" onClose={() => setError(null)}>{error}</Alert>
        <Alert kind="success" onClose={() => setSuccess(null)}>{success}</Alert>

        <div className="field">
          <label className="field-label">File</label>
          <select className="select" value={selected} onChange={(e) => setSelected(e.target.value)} disabled={saving}>
            <option value="">— Choose a file —</option>
            {files.map(f => <option key={f.name} value={f.name}>{f.name}</option>)}
          </select>
        </div>

        <div className="field">
          <label className="field-label">Content to append</label>
          <textarea
            className="textarea"
            placeholder="Add more facts here…"
            value={content}
            onChange={(e) => setContent(e.target.value)}
            disabled={saving}
          />
        </div>

        <div className="row" style={{ justifyContent: 'flex-end', gap: 10 }}>
          <button className="btn btn-ghost" onClick={() => navigate('/files')} disabled={saving}>
            Back
          </button>
          <button className="btn btn-primary" onClick={submit} disabled={saving}>
            {saving ? 'Appending…' : 'Append'}
          </button>
        </div>
      </div>
    </>
  );
}
