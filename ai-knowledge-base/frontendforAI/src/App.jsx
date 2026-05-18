import { Routes, Route, Navigate } from 'react-router-dom';
import Sidebar from './components/Sidebar';
import ChatPage from './pages/ChatPage';
import FileListPage from './pages/FileListPage';
import CreateFilePage from './pages/CreateFilePage';
import AppendContentPage from './pages/AppendContentPage';
import ViewFilePage from './pages/ViewFilePage';

export default function App() {
  return (
    <div className="app-shell">
      <Sidebar />
      <main className="main">
        <Routes>
          <Route path="/" element={<ChatPage />} />
          <Route path="/files" element={<FileListPage />} />
          <Route path="/files/new" element={<CreateFilePage />} />
          <Route path="/files/edit" element={<AppendContentPage />} />
          <Route path="/files/view/:fileName" element={<ViewFilePage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  );
}
