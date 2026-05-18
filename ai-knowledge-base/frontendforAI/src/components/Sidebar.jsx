import { NavLink } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { HealthApi } from '../services/api';

const links = [
  { to: '/',           label: 'Ask AI',         icon: '✦' },
  { to: '/files',      label: 'Knowledge Base', icon: '◍' },
  { to: '/files/new',  label: 'New File',       icon: '+' },
  { to: '/files/edit', label: 'Add Content',    icon: '✎' }
];

export default function Sidebar() {
  const [status, setStatus] = useState({ online: false, model: 'tinyllama' });

  useEffect(() => {
    HealthApi.status()
      .then(r => setStatus({ online: true, model: r?.data?.model || 'tinyllama' }))
      .catch(() => setStatus({ online: false, model: 'tinyllama' }));
  }, []);

  return (
    <aside className="sidebar">
      <div className="brand">
        <div className="brand-mark">K.</div>
        <div className="brand-text">
          <div className="brand-title">Knowledge Codex</div>
          <div className="brand-sub">Local · TinyLlama</div>
        </div>
      </div>

      <div className="nav-label">Workspace</div>
      <nav className="nav">
        {links.map(l => (
          <NavLink key={l.to} to={l.to} end={l.to === '/'}>
            <span className="nav-icon">{l.icon}</span>
            <span>{l.label}</span>
          </NavLink>
        ))}
      </nav>

      <div className="sidebar-footer">
        <div>
          <span className="status-dot" style={{ background: status.online ? 'var(--leaf)' : 'var(--accent)' }} />
          {status.online ? 'Backend live' : 'Backend offline'}
        </div>
        <div style={{ marginTop: 6 }}>Model · {status.model}</div>
      </div>
    </aside>
  );
}
