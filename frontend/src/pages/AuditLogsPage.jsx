import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { AuditLogService } from '../api/apiServices';

const AuditLogsPage = () => {
    const [startDate, setStartDate] = useState('2026-01-01T00:00');
    const [endDate, setEndDate] = useState('2026-12-31T23:59');
    const [logs, setLogs] = useState([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const formatLocalDateTime = (dt) => (dt.length === 16 ? `${dt}:00` : dt);

    const fetchLogs = async (e) => {
        e.preventDefault();
        if (!startDate || !endDate) return;

        try {
            setLoading(true);
            setError(null);
            const res = await AuditLogService.getLogs(
                formatLocalDateTime(startDate),
                formatLocalDateTime(endDate)
            );
            setLogs(res.data);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="page">
            <h1>Журнал аудиту</h1>

            <form onSubmit={fetchLogs} className="card form-row">
                <label>
                    Від:
                    <input
                        type="datetime-local"
                        value={startDate}
                        onChange={(e) => setStartDate(e.target.value)}
                    />
                </label>
                <label>
                    До:
                    <input
                        type="datetime-local"
                        value={endDate}
                        onChange={(e) => setEndDate(e.target.value)}
                    />
                </label>
                <button type="submit" disabled={loading}>
                    {loading ? 'Завантаження...' : 'Отримати логи'}
                </button>
            </form>

            {error && <div className="error">Помилка: {error}</div>}

            <div className="card">
                <table>
                    <thead>
                    <tr>
                        <th>Log ID</th>
                        <th>Час</th>
                        <th>Дія</th>
                        <th>Документ</th>
                        <th>Користувач (UUID)</th>
                    </tr>
                    </thead>
                    <tbody>
                    {logs.length === 0 ? (
                        <tr>
                            <td colSpan="5" className="muted">Записів не знайдено</td>
                        </tr>
                    ) : (
                        logs.map((log) => (
                            <tr key={log.logId}>
                                <td>{log.logId}</td>
                                <td>{log.createdAt}</td>
                                <td><strong>{log.action}</strong></td>
                                <td>
                                    {log.documentId ? (
                                        <Link to={`/documents/${log.documentId}`}>
                                            Документ #{log.documentId}
                                        </Link>
                                    ) : (
                                        '—'
                                    )}
                                </td>
                                <td><code>{log.userId || '—'}</code></td>
                            </tr>
                        ))
                    )}
                    </tbody>
                </table>
            </div>
        </div>
    );
};

export default AuditLogsPage;