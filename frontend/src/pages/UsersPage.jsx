import React, { useState } from 'react';
import { UserService } from '../api/apiServices';

const UsersPage = () => {
    const [uuid, setUuid] = useState('');
    const [email, setEmail] = useState('');
    const [user, setUser] = useState(null);
    const [error, setError] = useState(null);

    const handleSearchById = async (e) => {
        e.preventDefault();
        if (!uuid.trim()) return;
        try {
            setError(null);
            const res = await UserService.getUser(uuid.trim());
            setUser(res.data);
        } catch (err) {
            setUser(null);
            setError(err.response?.data?.message || 'Користувача не знайдено');
        }
    };

    const handleSearchByEmail = async (e) => {
        e.preventDefault();
        if (!email.trim()) return;
        try {
            setError(null);
            const res = await UserService.getUserByEmail(email.trim());
            setUser(res.data);
        } catch (err) {
            setUser(null);
            setError(err.response?.data?.message || 'Користувача не знайдено');
        }
    };

    return (
        <div className="page">
            <h1>Користувачі</h1>

            <div className="grid-2">
                <form onSubmit={handleSearchById} className="card">
                    <h3>Пошук за UUID</h3>
                    <div className="form-row">
                        <input
                            type="text"
                            value={uuid}
                            onChange={(e) => setUuid(e.target.value)}
                            placeholder="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
                        />
                        <button type="submit">Знайти</button>
                    </div>
                </form>

                <form onSubmit={handleSearchByEmail} className="card">
                    <h3>Пошук за Email</h3>
                    <div className="form-row">
                        <input
                            type="email"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            placeholder="user@example.com"
                        />
                        <button type="submit">Знайти</button>
                    </div>
                </form>
            </div>

            {error && <div className="error">{error}</div>}

            {user && (
                <div className="card">
                    <h3>Профіль користувача</h3>
                    <table>
                        <tbody>
                        <tr>
                            <th>UUID</th>
                            <td><code>{user.userId}</code></td>
                        </tr>
                        <tr>
                            <th>Username</th>
                            <td>{user.username}</td>
                        </tr>
                        <tr>
                            <th>Email</th>
                            <td>{user.email}</td>
                        </tr>
                        <tr>
                            <th>Група</th>
                            <td><span className="badge">{user.userGroup}</span></td>
                        </tr>
                        <tr>
                            <th>Створено</th>
                            <td>{user.createdAt || '—'}</td>
                        </tr>
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
};

export default UsersPage;