import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const LoginPage = ({ initialMode = 'login' }) => {
    const [mode, setMode] = useState(initialMode); // 'login' | 'register'
    const [identifier, setIdentifier] = useState('');
    const [username, setUsername] = useState('');
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const { login, register, isAuthenticated } = useAuth();
    const navigate = useNavigate();

    if (isAuthenticated) {
        return <Navigate to="/" replace />;
    }

    const switchMode = (nextMode) => {
        setMode(nextMode);
        setError(null);
        navigate(nextMode === 'register' ? '/register' : '/login', { replace: true });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError(null);

        if (mode === 'register') {
            if (password.length < 6) {
                setError('Пароль повинен містити щонайменше 6 символів');
                return;
            }
            if (password !== confirmPassword) {
                setError('Паролі не співпадають');
                return;
            }
        }

        setLoading(true);
        try {
            if (mode === 'login') {
                await login(identifier, password);
            } else {
                await register(username, email, password);
            }
            navigate('/');
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="page" style={{ maxWidth: '460px', margin: '40px auto' }}>
            <h1>{mode === 'login' ? 'Вхід у систему' : 'Реєстрація користувача'}</h1>

            <div className="tabs">
                <button
                    type="button"
                    className={mode === 'login' ? 'active' : ''}
                    onClick={() => switchMode('login')}
                >
                    Вхід
                </button>
                <button
                    type="button"
                    className={mode === 'register' ? 'active' : ''}
                    onClick={() => switchMode('register')}
                >
                    Реєстрація
                </button>
            </div>

            {error && <div className="error">{error}</div>}

            <form onSubmit={handleSubmit} className="card">
                {mode === 'login' ? (
                    <div style={{ marginBottom: '12px' }}>
                        <label style={{ display: 'block', marginBottom: '4px' }}>Email або Username</label>
                        <input
                            type="text"
                            value={identifier}
                            onChange={(e) => setIdentifier(e.target.value)}
                            placeholder="user@example.com"
                            style={{ width: '100%' }}
                            required
                        />
                    </div>
                ) : (
                    <>
                        <div style={{ marginBottom: '12px' }}>
                            <label style={{ display: 'block', marginBottom: '4px' }}>Ім’я користувача (Username)</label>
                            <input
                                type="text"
                                value={username}
                                onChange={(e) => setUsername(e.target.value)}
                                placeholder="username"
                                style={{ width: '100%' }}
                                required
                            />
                        </div>
                        <div style={{ marginBottom: '12px' }}>
                            <label style={{ display: 'block', marginBottom: '4px' }}>Email</label>
                            <input
                                type="email"
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                                placeholder="user@example.com"
                                style={{ width: '100%' }}
                                required
                            />
                        </div>
                    </>
                )}

                <div style={{ marginBottom: mode === 'register' ? '12px' : '16px' }}>
                    <label style={{ display: 'block', marginBottom: '4px' }}>
                        {mode === 'register' ? 'Пароль (мінімум 6 символів)' : 'Пароль'}
                    </label>
                    <input
                        type="password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="••••••••"
                        minLength={mode === 'register' ? 6 : undefined}
                        style={{ width: '100%' }}
                        required
                    />
                </div>

                {mode === 'register' && (
                    <div style={{ marginBottom: '16px' }}>
                        <label style={{ display: 'block', marginBottom: '4px' }}>Підтвердження пароля</label>
                        <input
                            type="password"
                            value={confirmPassword}
                            onChange={(e) => setConfirmPassword(e.target.value)}
                            placeholder="••••••••"
                            minLength={6}
                            style={{ width: '100%' }}
                            required
                        />
                        <p className="muted" style={{ fontSize: '12px', margin: '6px 0 0 0' }}>
                            Публічна реєстрація створює обліковий запис із роллю <strong>USER</strong>.
                        </p>
                    </div>
                )}

                <button type="submit" disabled={loading} style={{ width: '100%' }}>
                    {loading ? 'Завантаження...' : (mode === 'login' ? 'Увійти' : 'Зареєструватися')}
                </button>
            </form>
        </div>
    );
};

export default LoginPage;
