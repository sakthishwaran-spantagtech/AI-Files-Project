import { useEffect, useRef, useState } from 'react';
import { ChatApi, FileApi } from '../services/api';
import Spinner from '../components/Spinner';
import Alert from '../components/Alert';

const SUGGESTIONS = [
  'What is the price of the MacBook Pro 14 inch?',
  'Compare the iPhone 15 Pro and the Galaxy S24 Ultra',
  'Which laptop is best for developers?',
  'What accessories do you recommend with a Mac?'
];

export default function ChatPage() {
  const [files, setFiles] = useState([]);
  const [scope, setScope] = useState('');        // '' = all files
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const bottomRef = useRef(null);

  useEffect(() => {
    FileApi.listFiles()
      .then(r => setFiles(r.data || []))
      .catch(e => setError(e.userMessage));
  }, []);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading]);

  const send = async (text) => {
    const question = (text ?? input).trim();
    if (!question || loading) return;

    setError(null);
    setMessages(prev => [...prev, { role: 'user', text: question }]);
    setInput('');
    setLoading(true);

    try {
      const resp = await ChatApi.ask(question, scope || null);
      const data = resp.data;
      setMessages(prev => [...prev, {
        role: 'assistant',
        text: data.answer,
        sources: data.sources || [],
        ms: data.generationTimeMs
      }]);
    } catch (e) {
      setError(e.userMessage);
      setMessages(prev => [...prev, {
        role: 'assistant',
        text: '⚠️ ' + (e.userMessage || 'Could not generate an answer.'),
        sources: [],
        ms: 0
      }]);
    } finally {
      setLoading(false);
    }
  };

  const onKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      send();
    }
  };

  return (
    <>
      <div className="page-head">
        <div className="page-head-left">
          <div className="page-eyebrow">Conversation</div>
          <h1 className="page-title">Ask anything in your codex.</h1>
          <p className="page-sub">
            TinyLlama answers grounded in your local <code>.txt</code> files. No internet calls, no telemetry.
          </p>
        </div>
      </div>

      <div className="chat-page">
        <div className="chat-controls">
          <label className="field-label" style={{ whiteSpace: 'nowrap' }}>Scope</label>
          <select className="select" value={scope} onChange={(e) => setScope(e.target.value)}>
            <option value="">All knowledge files</option>
            {files.map(f => <option key={f.name} value={f.name}>{f.name}</option>)}
          </select>
          {messages.length > 0 && (
            <>
              <div className="spacer" />
              <button className="btn btn-ghost" onClick={() => setMessages([])}>Clear chat</button>
            </>
          )}
        </div>

        <Alert kind="error" onClose={() => setError(null)}>{error}</Alert>

        <div className="messages">
          {messages.length === 0 && !loading && (
            <div className="messages-empty">
              <div className="messages-empty-mark">K.</div>
              <div className="messages-empty-title">Start a conversation</div>
              <div className="messages-empty-sub">
                Pick a scope above or ask across every file. Try one of these to get going:
              </div>
              <div className="suggested-questions">
                {SUGGESTIONS.map(q => (
                  <button key={q} onClick={() => send(q)}>{q}</button>
                ))}
              </div>
            </div>
          )}

          {messages.map((m, i) => (
            <div key={i} className={`msg ${m.role}`}>
              <div className="msg-avatar">{m.role === 'user' ? 'U' : 'K'}</div>
              <div>
                <div className="msg-body">
                  <div className="msg-text">{m.text}</div>
                  {m.role === 'assistant' && m.sources?.length > 0 && (
                    <div className="msg-sources">
                      <span className="msg-sources-label">Sources</span>
                      {m.sources.map(s => (
                        <span key={s} className="source-pill">{s}</span>
                      ))}
                    </div>
                  )}
                </div>
                {m.role === 'assistant' && m.ms > 0 && (
                  <div className="msg-meta">Generated in {(m.ms / 1000).toFixed(2)}s</div>
                )}
              </div>
            </div>
          ))}

          {loading && (
            <div className="msg assistant">
              <div className="msg-avatar">K</div>
              <div className="msg-body">
                <Spinner label="TinyLlama is reading your knowledge base…" />
              </div>
            </div>
          )}

          <div ref={bottomRef} />
        </div>

        <div className="composer">
          <div className="composer-row">
            <textarea
              placeholder="Ask a question…  (Enter to send, Shift+Enter for newline)"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={onKeyDown}
              disabled={loading}
            />
            <button
              className="btn btn-primary"
              onClick={() => send()}
              disabled={loading || !input.trim()}
            >
              {loading ? 'Sending…' : 'Send →'}
            </button>
          </div>
        </div>
      </div>
    </>
  );
}
