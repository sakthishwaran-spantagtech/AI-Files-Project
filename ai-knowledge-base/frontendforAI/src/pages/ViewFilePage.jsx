import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { FileApi } from '../services/api';
import Alert from '../components/Alert';
import Spinner from '../components/Spinner';

export default function ViewFilePage() {
  const { fileName } = useParams();
  const [content, setContent] = useState('');
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  useEffect(() => {
    setLoading(true);
    FileApi.readFile(fileName)
      .then(r => setContent(r.data?.content || ''))
      .catch(e => setError(e.userMessage))
      .finally(() => setLoading(false));
  }, [fileName]);

  return (
    <>
      <div className="page-head">
        <div className="page-head-left">
          <div className="page-eyebrow">File</div>
          <h1 className="page-title" style={{ fontStyle: 'italic' }}>{fileName}</h1>
          <p className="page-sub">
            Raw plain-text contents below. Use “Append” to add more, or “Delete” to remove the file.
          </p>
        </div>
        <div className="row" style={{ gap: 10 }}>
          <button className="btn btn-ghost" onClick={() => navigate('/files')}>← Back</button>
          <button className="btn btn-primary" onClick={() => navigate(`/files/edit?file=${encodeURIComponent(fileName)}`)}>
            Append
          </button>
        </div>
      </div>

      <Alert kind="error" onClose={() => setError(null)}>{error}</Alert>

      {loading ? <Spinner label="Reading file…" /> : (
        <div className="file-viewer">{content || '(empty file)'}</div>
      )}
    </>
  );
}
