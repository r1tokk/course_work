import React, { useState } from 'react';
import { BrowserRouter as Router, Routes, Route, NavLink, useNavigate } from 'react-router-dom';
import SearchPage from './pages/SearchPage';
import DocumentPage from './pages/DocumentPage';
import CategoriesPage from './pages/CategoriesPage';
import UsersPage from './pages/UsersPage';
import AuditLogsPage from './pages/AuditLogsPage';
import BenchmarksPage from './pages/BenchmarksPage';
import './App.css';

const QuickDocJump = () => {
    const [docId, setDocId] = useState('');
    const navigate = useNavigate();

    const handleGo = (e) => {
        e.preventDefault();
        if (docId.trim()) {
            navigate(`/documents/${docId.trim()}`);
            setDocId('');
        }
    };

    return (
        <form onSubmit={handleGo} className="quick-jump">
            <input
                type="number"
                value={docId}
                onChange={(e) => setDocId(e.target.value)}
                placeholder="ID документа..."
            />
            <button type="submit">Відкрити</button>
        </form>
    );
};

function App() {
    return (
        <Router>
            <header className="navbar">
                <nav className="nav-links">
                    <NavLink to="/" end>Пошук</NavLink>
                    <NavLink to="/categories">Категорії</NavLink>
                    <NavLink to="/users">Користувачі</NavLink>
                    <NavLink to="/audit">Аудит</NavLink>
                    <NavLink to="/benchmarks">Бенчмарки</NavLink>
                </nav>
                <QuickDocJump />
            </header>

            <main className="container">
                <Routes>
                    <Route path="/" element={<SearchPage />} />
                    <Route path="/documents/:id" element={<DocumentPage />} />
                    <Route path="/categories" element={<CategoriesPage />} />
                    <Route path="/users" element={<UsersPage />} />
                    <Route path="/audit" element={<AuditLogsPage />} />
                    <Route path="/benchmarks" element={<BenchmarksPage />} />
                </Routes>
            </main>
        </Router>
    );
}

export default App;