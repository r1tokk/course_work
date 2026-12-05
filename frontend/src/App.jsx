import { useState } from 'react';
import { BrowserRouter as Router, Routes, Route, NavLink, Navigate, useNavigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import SearchPage from './pages/SearchPage';
import MyDocumentsPage from './pages/MyDocumentsPage';
import DocumentPage from './pages/DocumentPage';
import DocumentEditorPage from './pages/DocumentEditorPage';
import CategoriesPage from './pages/CategoriesPage';
import AdminPanelPage from './pages/AdminPanelPage';
import LoginPage from './pages/LoginPage';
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

const RequireAuth = ({ children }) => {
    const { isAuthenticated, loading } = useAuth();
    if (loading) return <div className="page">Перевірка сесії...</div>;
    if (!isAuthenticated) return <Navigate to="/login" replace />;
    return children;
};

const RequireAdmin = ({ children }) => {
    const { isAuthenticated, isAdmin, loading } = useAuth();
    if (loading) return <div className="page">Перевірка прав доступу...</div>;
    if (!isAuthenticated) return <Navigate to="/login" replace />;
    if (!isAdmin) {
        return (
            <div className="page">
                <div className="error">
                    Доступ заборонено: адмін-панель доступна лише для групи ADMIN.
                </div>
            </div>
        );
    }
    return children;
};

const Navbar = () => {
    const { user, isAuthenticated, isAdmin, logout } = useAuth();
    const navigate = useNavigate();

    const handleLogout = () => {
        logout();
        navigate('/login');
    };

    return (
        <header className="navbar">
            <nav className="nav-links">
                {isAuthenticated ? (
                    <>
                        <NavLink to="/" end>Пошук</NavLink>
                        <NavLink to="/my-documents">Мої документи</NavLink>
                        <NavLink to="/documents/new">+ Новий документ</NavLink>
                        <NavLink to="/categories">Категорії</NavLink>
                        {isAdmin && <NavLink to="/admin">Адмін-панель</NavLink>}
                    </>
                ) : (
                    <>
                        <NavLink to="/login">Вхід</NavLink>
                        <NavLink to="/register">Реєстрація</NavLink>
                    </>
                )}
            </nav>

            <div className="form-row">
                {isAuthenticated && <QuickDocJump />}
                {isAuthenticated && (
                    <>
                        <span className="badge">
                            {user.username} ({user.userGroup})
                        </span>
                        <button type="button" onClick={handleLogout}>
                            Вийти
                        </button>
                    </>
                )}
            </div>
        </header>
    );
};

function App() {
    return (
        <AuthProvider>
            <Router>
                <Navbar />

                <main className="container">
                    <Routes>
                        <Route path="/login" element={<LoginPage key="login" initialMode="login" />} />
                        <Route path="/register" element={<LoginPage key="register" initialMode="register" />} />
                        <Route path="/" element={<RequireAuth><SearchPage /></RequireAuth>} />
                        <Route path="/my-documents" element={<RequireAuth><MyDocumentsPage /></RequireAuth>} />
                        <Route path="/documents/new" element={<RequireAuth><DocumentEditorPage /></RequireAuth>} />
                        <Route path="/documents/:id/edit" element={<RequireAuth><DocumentEditorPage /></RequireAuth>} />
                        <Route path="/documents/:id" element={<RequireAuth><DocumentPage /></RequireAuth>} />
                        <Route path="/categories" element={<RequireAuth><CategoriesPage /></RequireAuth>} />
                        <Route path="/admin" element={<RequireAdmin><AdminPanelPage /></RequireAdmin>} />
                        <Route path="/audit" element={<Navigate to="/admin?tab=audit" replace />} />
                        <Route path="/users" element={<Navigate to="/admin?tab=users" replace />} />
                        <Route path="/benchmarks" element={<Navigate to="/admin" replace />} />
                    </Routes>
                </main>
            </Router>
        </AuthProvider>
    );
}

export default App;
