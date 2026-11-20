import React, { useState, useEffect } from 'react';
import { BenchmarkService } from '../api/apiServices';

const BenchmarksPage = () => {
    const [scenarios, setScenarios] = useState([]);
    const [selectedScenario, setSelectedScenario] = useState('COMPOSITE_BTREE');
    const [iterations, setIterations] = useState(5);
    const [includeExplain, setIncludeExplain] = useState(true);

    const [documentId, setDocumentId] = useState('');
    const [searchTerm, setSearchTerm] = useState('PostgreSQL');
    const [ftsQuery, setFtsQuery] = useState('курсова & бази');
    const [jsonFilter, setJsonFilter] = useState('{"status": "published"}');
    const [startDate, setStartDate] = useState('2026-01-01T00:00');
    const [endDate, setEndDate] = useState('2026-01-07T00:00');

    const [results, setResults] = useState([]);
    const [expandedPlans, setExpandedPlans] = useState({});
    const [loadingAll, setLoadingAll] = useState(false);
    const [runningScenario, setRunningScenario] = useState(null);
    const [error, setError] = useState(null);

    useEffect(() => {
        const loadScenarios = async () => {
            try {
                const res = await BenchmarkService.getScenarios();
                setScenarios(res.data);
                if (res.data.length > 0) {
                    setSelectedScenario(res.data[0].scenario);
                }
            } catch (err) {
                setError(err.response?.data?.message || err.message);
            }
        };
        loadScenarios();
    }, []);

    const formatLocalDateTime = (dt) => (dt && dt.length === 16 ? `${dt}:00` : dt);

    const buildParams = (scenarioName, useCustomParams) => {
        const params = {
            iterations: Number(iterations) || 5,
            includeExplain,
        };

        if (!useCustomParams) return params;

        if ((scenarioName === 'COMPOSITE_BTREE' || scenarioName === 'PARTIAL_PDF') && documentId.trim()) {
            params.documentId = Number(documentId);
        }
        if (scenarioName === 'HASH_EXACT_MATCH' && searchTerm.trim()) {
            params.searchTerm = searchTerm.trim();
        }
        if ((scenarioName === 'GIN_FTS' || scenarioName === 'LIKE_FTS_BASELINE') && ftsQuery.trim()) {
            params.ftsQuery = ftsQuery.trim();
        }
        if (scenarioName === 'GIN_JSONB' && jsonFilter.trim()) {
            params.jsonFilter = jsonFilter.trim();
        }
        if (scenarioName === 'BRIN_TIME_RANGE' && startDate && endDate) {
            params.start = formatLocalDateTime(startDate);
            params.end = formatLocalDateTime(endDate);
        }

        return params;
    };

    const upsertResult = (newResult) => {
        setResults((prev) => {
            const idx = prev.findIndex((r) => r.scenario === newResult.scenario);
            if (idx === -1) return [...prev, newResult];
            const updated = [...prev];
            updated[idx] = newResult;
            return updated;
        });
    };

    const handleRunSingle = async (scenarioName, useCustomParams = false) => {
        try {
            setRunningScenario(scenarioName);
            setError(null);
            const params = buildParams(scenarioName, useCustomParams);
            const res = await BenchmarkService.runScenario(scenarioName, params);
            upsertResult(res.data);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setRunningScenario(null);
        }
    };

    const handleRunCustomForm = (e) => {
        e.preventDefault();
        if (!selectedScenario) return;
        handleRunSingle(selectedScenario, true);
    };

    const handleRunAll = async () => {
        try {
            setLoadingAll(true);
            setError(null);
            const res = await BenchmarkService.runAll(Number(iterations) || 5, includeExplain);
            setResults(res.data);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoadingAll(false);
        }
    };

    const togglePlan = (scenarioName) => {
        setExpandedPlans((prev) => ({
            ...prev,
            [scenarioName]: !prev[scenarioName],
        }));
    };

    const isBusy = loadingAll || runningScenario !== null;

    return (
        <div className="page">
            <h1>Бенчмаркінг запитів БД</h1>

            {/* Глобальні налаштування запуску */}
            <section className="card">
                <div className="card-header">
                    <h3>Загальні параметри</h3>
                    {results.length > 0 && (
                        <button type="button" onClick={() => setResults([])} disabled={isBusy}>
                            Очистити результати
                        </button>
                    )}
                </div>

                <div className="form-row">
                    <label style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        Ітерацій (1–50):
                        <input
                            type="number"
                            min="1"
                            max="50"
                            value={iterations}
                            onChange={(e) => setIterations(e.target.value)}
                            style={{ width: '90px', flex: 'none' }}
                        />
                    </label>

                    <label style={{ display: 'flex', alignItems: 'center', gap: '6px', cursor: 'pointer' }}>
                        <input
                            type="checkbox"
                            checked={includeExplain}
                            onChange={(e) => setIncludeExplain(e.target.checked)}
                            style={{ flex: 'none' }}
                        />
                        Включити EXPLAIN (ANALYZE, BUFFERS)
                    </label>

                    <button type="button" onClick={handleRunAll} disabled={isBusy}>
                        {loadingAll ? 'Виконання всіх сценаріїв...' : 'Запустити всі сценарії'}
                    </button>
                </div>
            </section>

            {/* Запуск конкретного сценарію з власними параметрами */}
            <form onSubmit={handleRunCustomForm} className="card">
                <h3>Запуск окремого сценарію з параметрами</h3>
                <div className="form-row">
                    <select
                        value={selectedScenario}
                        onChange={(e) => setSelectedScenario(e.target.value)}
                        disabled={isBusy}
                    >
                        {scenarios.map((s) => (
                            <option key={s.scenario} value={s.scenario}>
                                {s.scenario} — {s.description}
                            </option>
                        ))}
                    </select>

                    {(selectedScenario === 'COMPOSITE_BTREE' || selectedScenario === 'PARTIAL_PDF') && (
                        <input
                            type="number"
                            value={documentId}
                            onChange={(e) => setDocumentId(e.target.value)}
                            placeholder={selectedScenario === 'PARTIAL_PDF' ? 'documentId (дефолт: 21)' : 'documentId (дефолт: 100)'}
                        />
                    )}

                    {selectedScenario === 'HASH_EXACT_MATCH' && (
                        <input
                            type="text"
                            value={searchTerm}
                            onChange={(e) => setSearchTerm(e.target.value)}
                            placeholder="Пошуковий термін (напр. PostgreSQL)"
                        />
                    )}

                    {(selectedScenario === 'GIN_FTS' || selectedScenario === 'LIKE_FTS_BASELINE') && (
                        <input
                            type="text"
                            value={ftsQuery}
                            onChange={(e) => setFtsQuery(e.target.value)}
                            placeholder="Ключові слова (напр. курсова & бази)"
                        />
                    )}

                    {selectedScenario === 'GIN_JSONB' && (
                        <input
                            type="text"
                            value={jsonFilter}
                            onChange={(e) => setJsonFilter(e.target.value)}
                            placeholder='{"status": "published"}'
                        />
                    )}

                    {selectedScenario === 'BRIN_TIME_RANGE' && (
                        <>
                            <input
                                type="datetime-local"
                                value={startDate}
                                onChange={(e) => setStartDate(e.target.value)}
                            />
                            <input
                                type="datetime-local"
                                value={endDate}
                                onChange={(e) => setEndDate(e.target.value)}
                            />
                        </>
                    )}

                    <button type="submit" disabled={isBusy || !selectedScenario}>
                        {runningScenario === selectedScenario ? 'Виконання...' : 'Запустити тест'}
                    </button>
                </div>
            </form>

            {error && <div className="error">Помилка: {error}</div>}

            {/* Доступні сценарії */}
            <section className="card">
                <h3>Доступні сценарії ({scenarios.length})</h3>
                {scenarios.length === 0 ? (
                    <p className="muted">Сценарії завантажуються або недоступні</p>
                ) : (
                    <table>
                        <thead>
                        <tr>
                            <th>Сценарій</th>
                            <th>Таблиця</th>
                            <th>Опис</th>
                            <th>Дія</th>
                        </tr>
                        </thead>
                        <tbody>
                        {scenarios.map((s) => (
                            <tr key={s.scenario}>
                                <td><code>{s.scenario}</code></td>
                                <td><span className="badge">{s.tableName}</span></td>
                                <td>{s.description}</td>
                                <td>
                                    <button
                                        type="button"
                                        onClick={() => handleRunSingle(s.scenario, false)}
                                        disabled={isBusy}
                                    >
                                        {runningScenario === s.scenario ? 'Тест...' : 'Запустити'}
                                    </button>
                                </td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                )}
            </section>

            {/* Зведена таблиця результатів */}
            {results.length > 0 && (
                <section className="card">
                    <h3>Зведені результати замірів</h3>
                    <table>
                        <thead>
                        <tr>
                            <th>Сценарій</th>
                            <th>Рядків</th>
                            <th>Min (мс)</th>
                            <th>Avg (мс)</th>
                            <th>Max (мс)</th>
                            <th>PG Plan (мс)</th>
                            <th>PG Exec (мс)</th>
                        </tr>
                        </thead>
                        <tbody>
                        {results.map((r) => (
                            <tr key={r.scenario}>
                                <td>
                                    <strong>{r.scenario}</strong>
                                    <div className="muted" style={{ fontSize: '12px' }}>{r.tableName}</div>
                                </td>
                                <td>{r.rowsMatched}</td>
                                <td>{r.minTimeMs}</td>
                                <td><strong>{r.avgTimeMs}</strong></td>
                                <td>{r.maxTimeMs}</td>
                                <td>{r.dbPlanningTimeMs ?? '—'}</td>
                                <td><strong>{r.dbExecutionTimeMs ?? '—'}</strong></td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                </section>
            )}

            {/* Деталі по кожному виконаному сценарію + EXPLAIN ANALYZE */}
            {results.map((r) => (
                <section key={r.scenario} className="card">
                    <div className="card-header">
                        <div>
                            <strong>{r.scenario}</strong>{' '}
                            <span className="badge">{r.tableName}</span>
                        </div>
                        <span className="muted" style={{ fontSize: '13px' }}>
                            Ітерацій: {r.iterations} | Знайдено рядків: {r.rowsMatched} | Avg: {r.avgTimeMs} мс
                        </span>
                    </div>

                    <p className="muted" style={{ marginTop: 0 }}>{r.description}</p>
                    <pre>{r.sql}</pre>

                    {r.runsMs && r.runsMs.length > 0 && (
                        <p style={{ fontSize: '13px' }}>
                            <strong>Прогони (мс):</strong> {r.runsMs.join(' • ')}
                        </p>
                    )}

                    {r.explainPlan && r.explainPlan.length > 0 && (
                        <div>
                            <button
                                type="button"
                                onClick={() => togglePlan(r.scenario)}
                            >
                                {expandedPlans[r.scenario]
                                    ? 'Сховати EXPLAIN (ANALYZE, BUFFERS)'
                                    : 'Показати EXPLAIN (ANALYZE, BUFFERS)'}
                            </button>
                            {expandedPlans[r.scenario] && (
                                <pre style={{ marginTop: '10px' }}>{r.explainPlan.join('\n')}</pre>
                            )}
                        </div>
                    )}
                </section>
            ))}
        </div>
    );
};

export default BenchmarksPage;