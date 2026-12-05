import { useState, useEffect, useCallback } from 'react';
import { useSearchParams } from 'react-router-dom';
import { AdminService, IndexService } from '../api/apiServices';
import BenchmarksPage from './BenchmarksPage';
import UsersPage from './UsersPage';
import AuditLogsPage from './AuditLogsPage';

const VALID_TABS = new Set(['benchmarks', 'indexes', 'users', 'audit']);

const getServerBadgeClass = (serverName) => {
    if (serverName === 'backend-1') return 'badge badge-success';
    if (serverName === 'backend-2') return 'badge badge-warn';
    return 'badge';
};

const formatUptime = (seconds) => {
    if (seconds == null) return '—';
    const hrs = Math.floor(seconds / 3600);
    const mins = Math.floor((seconds % 3600) / 60);
    const secs = seconds % 60;
    if (hrs > 0) return `${hrs} год ${mins} хв ${secs} с`;
    if (mins > 0) return `${mins} хв ${secs} с`;
    return `${secs} с`;
};

const formatStartedAt = (isoString) => {
    if (!isoString) return '—';
    try {
        return new Date(isoString).toLocaleString('uk-UA');
    } catch {
        return isoString;
    }
};

const AdminPanelPage = () => {
    const [searchParams, setSearchParams] = useSearchParams();
    const tabParam = searchParams.get('tab');
    const activeTab = VALID_TABS.has(tabParam) ? tabParam : 'benchmarks';

    const handleSelectTab = (tab) => {
        if (tab === 'benchmarks') {
            setSearchParams({}, { replace: true });
        } else {
            setSearchParams({ tab }, { replace: true });
        }
    };

    const [serverInfo, setServerInfo] = useState(null);
    const [loadingServer, setLoadingServer] = useState(true);
    const [serverError, setServerError] = useState(null);

    const [lastBackendServer, setLastBackendServer] = useState(
        () => sessionStorage.getItem('last_backend_server') || ''
    );

    const [indexes, setIndexes] = useState([]);
    const [loadingIndexes, setLoadingIndexes] = useState(true);
    const [ensuringIndexes, setEnsuringIndexes] = useState(false);
    const [indexesError, setIndexesError] = useState(null);

    const loadServerInfo = useCallback(async () => {
        try {
            setLoadingServer(true);
            setServerError(null);
            const res = await AdminService.getServerInfo();
            setServerInfo(res.data);
        } catch (err) {
            setServerError(err.response?.data?.message || err.message);
        } finally {
            setLoadingServer(false);
        }
    }, []);

    const loadIndexes = useCallback(async () => {
        try {
            setLoadingIndexes(true);
            setIndexesError(null);
            const res = await IndexService.getAll();
            setIndexes(res.data);
        } catch (err) {
            setIndexesError(err.response?.data?.message || err.message);
        } finally {
            setLoadingIndexes(false);
        }
    }, []);

    const handleEnsureIndexes = async () => {
        try {
            setEnsuringIndexes(true);
            setIndexesError(null);
            const res = await IndexService.ensureAll();
            setIndexes(res.data);
        } catch (err) {
            setIndexesError(err.response?.data?.message || err.message);
        } finally {
            setEnsuringIndexes(false);
        }
    };

    useEffect(() => {
        let active = true;
        const init = async () => {
            try {
                const [serverRes, indexesRes] = await Promise.allSettled([
                    AdminService.getServerInfo(),
                    IndexService.getAll(),
                ]);
                if (!active) return;
                if (serverRes.status === 'fulfilled') {
                    setServerInfo(serverRes.value.data);
                } else {
                    const err = serverRes.reason;
                    setServerError(err?.response?.data?.message || err?.message || 'Помилка завантаження');
                }
                if (indexesRes.status === 'fulfilled') {
                    setIndexes(indexesRes.value.data);
                } else {
                    const err = indexesRes.reason;
                    setIndexesError(err?.response?.data?.message || err?.message || 'Помилка завантаження');
                }
            } catch (err) {
                if (active) {
                    setServerError(err?.message || 'Помилка завантаження');
                }
            } finally {
                if (active) {
                    setLoadingServer(false);
                    setLoadingIndexes(false);
                }
            }
        };
        init();
        return () => {
            active = false;
        };
    }, []);

    useEffect(() => {
        const handleBackendUpdated = (event) => {
            if (event?.detail) {
                setLastBackendServer(event.detail);
            }
        };
        window.addEventListener('backend-server-updated', handleBackendUpdated);
        return () => window.removeEventListener('backend-server-updated', handleBackendUpdated);
    }, []);

    const currentNodeName = serverInfo?.instanceName || lastBackendServer;

    return (
        <div className="page">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: '12px', marginBottom: '16px' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '12px', flexWrap: 'wrap' }}>
                    <h1 style={{ margin: 0 }}>Адмін-панель</h1>
                    <span className={getServerBadgeClass(currentNodeName)}>
                        Вузол: {currentNodeName || 'визначається...'}
                    </span>
                </div>

                <button type="button" onClick={loadServerInfo} disabled={loadingServer}>
                    {loadingServer ? 'Оновлення...' : 'Оновити вузол'}
                </button>
            </div>

            {serverError && <div className="error">Помилка отримання інформації про сервер: {serverError}</div>}

            <section className="card">
                <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                    <h3 style={{ margin: 0 }}>Інформація про поточний бекенд-сервер</h3>
                    <span className="muted" style={{ fontSize: '13px' }}>
                        Останній API-запит обробив:{' '}
                        <span className={getServerBadgeClass(lastBackendServer)}>
                            {lastBackendServer || 'невідомо'}
                        </span>
                    </span>
                </div>

                {!serverInfo ? (
                    <p className="muted">Завантаження інформації про сервер...</p>
                ) : (
                    <table>
                        <tbody>
                        <tr>
                            <th>Інстанс</th>
                            <td>
                                <span className={getServerBadgeClass(serverInfo.instanceName)}>
                                    {serverInfo.instanceName}
                                </span>
                            </td>
                        </tr>
                        <tr>
                            <th>Hostname контейнера</th>
                            <td><code>{serverInfo.hostname}</code></td>
                        </tr>
                        <tr>
                            <th>Порт і версія Java</th>
                            <td>
                                Порт: <code>{serverInfo.port}</code> | Java: <code>{serverInfo.javaVersion}</code>
                            </td>
                        </tr>
                        <tr>
                            <th>Аптайм</th>
                            <td>
                                <strong>{formatUptime(serverInfo.uptimeSeconds)}</strong>{' '}
                                <span className="muted" style={{ fontSize: '12px' }}>
                                    (запущено: {formatStartedAt(serverInfo.startedAt)})
                                </span>
                            </td>
                        </tr>
                        <tr>
                            <th>Ініціалізація індексів на старті</th>
                            <td>
                                <span className={`badge ${serverInfo.initIndexesOnStartup ? 'badge-success' : 'badge-warn'}`}>
                                    {serverInfo.initIndexesOnStartup ? 'Увімкнено (true)' : 'Вимкнено (false)'}
                                </span>
                            </td>
                        </tr>
                        </tbody>
                    </table>
                )}
            </section>

            <div className="tabs">
                <button
                    type="button"
                    className={activeTab === 'benchmarks' ? 'active' : ''}
                    onClick={() => handleSelectTab('benchmarks')}
                >
                    Бенчмаркінг БД
                </button>
                <button
                    type="button"
                    className={activeTab === 'indexes' ? 'active' : ''}
                    onClick={() => handleSelectTab('indexes')}
                >
                    Управління індексами ({indexes.length})
                </button>
                <button
                    type="button"
                    className={activeTab === 'users' ? 'active' : ''}
                    onClick={() => handleSelectTab('users')}
                >
                    Користувачі
                </button>
                <button
                    type="button"
                    className={activeTab === 'audit' ? 'active' : ''}
                    onClick={() => handleSelectTab('audit')}
                >
                    Аудит
                </button>
            </div>

            {activeTab === 'benchmarks' && <BenchmarksPage embedded />}

            {activeTab === 'indexes' && (
                <section className="card">
                    <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                        <h3 style={{ margin: 0 }}>Керовані індекси БД ({indexes.length})</h3>
                        <div className="form-row">
                            <button
                                type="button"
                                onClick={loadIndexes}
                                disabled={loadingIndexes || ensuringIndexes}
                            >
                                {loadingIndexes ? 'Оновлення...' : 'Оновити статуси'}
                            </button>
                            <button
                                type="button"
                                onClick={handleEnsureIndexes}
                                disabled={loadingIndexes || ensuringIndexes}
                            >
                                {ensuringIndexes ? 'Виконання...' : 'Створити відсутні + ANALYZE'}
                            </button>
                        </div>
                    </div>

                    {indexesError && <div className="error">Помилка індексів: {indexesError}</div>}

                    {indexes.length === 0 && !loadingIndexes ? (
                        <p className="muted">Дані про індекси відсутні</p>
                    ) : (
                        <table>
                            <thead>
                            <tr>
                                <th>Ім’я індексу / Опис</th>
                                <th>Таблиця</th>
                                <th>Тип</th>
                                <th>Статус</th>
                                <th>Розмір індексу</th>
                                <th>Розмір таблиці</th>
                            </tr>
                            </thead>
                            <tbody>
                            {indexes.map((idx) => (
                                <tr key={idx.id || idx.indexName}>
                                    <td>
                                        <code>{idx.indexName}</code>
                                        {idx.description && (
                                            <div className="muted" style={{ fontSize: '12px', marginTop: '3px' }}>
                                                {idx.description}
                                            </div>
                                        )}
                                    </td>
                                    <td><span className="badge">{idx.tableName}</span></td>
                                    <td>{idx.indexType}</td>
                                    <td>
                                        <span className={`badge ${idx.exists ? 'badge-success' : 'badge-warn'}`}>
                                            {idx.exists ? 'Активний' : 'Відсутній'}
                                        </span>
                                    </td>
                                    <td><strong>{idx.indexSizePretty || '—'}</strong></td>
                                    <td>{idx.tableSizePretty || '—'}</td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    )}
                </section>
            )}

            {activeTab === 'users' && <UsersPage embedded />}

            {activeTab === 'audit' && <AuditLogsPage embedded />}
        </div>
    );
};

export default AdminPanelPage;
