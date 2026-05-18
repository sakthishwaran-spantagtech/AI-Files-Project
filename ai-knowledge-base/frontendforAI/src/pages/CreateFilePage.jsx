import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { FileApi } from '../services/api';
import Alert from '../components/Alert';

export default function CreateFilePage() {
  const [name, setName] = useState('');
  const [content, setContent] = useState('');
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);
  const navigate = useNavigate();

  const submit = async () => {
    if (!name.trim()) {
      setError('File name is required');
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await FileApi.createFile({ fileName: name.trim(), content });
      navigate('/files');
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
          <div className="page-eyebrow">New entry</div>
          <h1 className="page-title">Create a knowledge file.</h1>
          <p className="page-sub">
            Add a topic-specific <code>.txt</code> file. Plain prose works best — TinyLlama will read it whole.
          </p>
        </div>
      </div>

      <div className="card" style={{ maxWidth: 820 }}>
        <Alert kind="error" onClose={() => setError(null)}>{error}</Alert>

        <div className="field">
          <label className="field-label">File name</label>
          <input
            className="input"
            placeholder="e.g. tablets, smartwatches, cameras"
            value={name}
            onChange={(e) => setName(e.target.value)}
            disabled={saving}
          />
          <div className="field-hint">
            Letters, digits, dashes and underscores only. The <code>.txt</code> suffix is added automatically.
          </div>
        </div>

        <div className="field">
          <label className="field-label">Content (optional)</label>
          <textarea
            className="textarea"
            placeholder="Paste any plain-text knowledge here. You can also append more later."
            value={content}
            onChange={(e) => setContent(e.target.value)}
            disabled={saving}
          />
        </div>

        <div className="row" style={{ justifyContent: 'flex-end', gap: 10 }}>
          <button className="btn btn-ghost" onClick={() => navigate('/files')} disabled={saving}>
            Cancel
          </button>
          <button className="btn btn-primary" onClick={submit} disabled={saving}>
            {saving ? 'Saving…' : 'Create file'}
          </button>
        </div>
      </div>
    </>
  );
}
