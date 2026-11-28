import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const LoginPage = () => {
    const [mode, setMode] = useState('login'); // 'login' | 'register'
    const [identifier, setIdentifier] = useState('');
    const [username, setUsername] = useState('');
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const { login, register } = useAuth();
    const navigate = useNavigate();

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError(null);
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
            <h1>{mode === 'login' ? 'Вхід у систему' : 'Реєстрація'}</h1>

            <div className="tabs">
                <button
                    type="button"
                    className={mode === 'login' ? 'active' : ''}
                    onClick={() => { setMode('login'); setError(null); }}
                >
                    Вхід
                </button>
                <button
                    type="button"
                    className={mode === 'register' ? 'active' : ''}
                    onClick={() => { setMode('register'); setError(null); }}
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
                            placeholder="admin@example.com"
                            style={{ width: '100%' }}
                            required
                        />
                    </div>
                ) : (
                    <>
                        <div style={{ marginBottom: '12px' }}>
                            <label style={{ display: 'block', marginBottom: '4px' }}>Username</label>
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

                <div style={{ marginBottom: '16px' }}>
                    <label style={{ display: 'block', marginBottom: '4px' }}>Пароль</label>
                    <input
                        type="password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="••••••••"
                        style={{ width: '100%' }}
                        required
                    />
                </div>

                <button type="submit" disabled={loading} style={{ width: '100%' }}>
                    {loading ? 'Завантаження...' : (mode === 'login' ? 'Увійти' : 'Створити акаунт')}
                </button>
            </form>
        </div>
    );
};

export default LoginPage;