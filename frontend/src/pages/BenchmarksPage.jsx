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

    const formatMs = (value) => (value == null ? '—' : `${value} мс`);

    const formatSpeedup = (factor) => (factor == null ? '—' : `${factor}x`);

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
            // Single API call returns both withIndex and withoutIndex phases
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
            // Single API call returns both phases for all scenarios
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

    const renderPhaseColumn = (title, phase, showExplain) => {
        if (!phase) {
            return (
                <div className="block-item">
                    <h4>{title}</h4>
                    <p className="muted">Дані відсутні</p>
                </div>
            );
        }

        return (
            <div className="block-item">
                <div className="card-header">
                    <strong>{title}</strong>
                    <span className="badge">Рядків: {phase.rowsMatched}</span>
                </div>

                <table>
                    <tbody>
                    <tr>
                        <th>Java Min / Avg / Max</th>
                        <td>
                            {phase.minTimeMs} / <strong>{phase.avgTimeMs}</strong> / {phase.maxTimeMs} мс
                        </td>
                    </tr>
                    <tr>
                        <th>Java Total</th>
                        <td>{formatMs(phase.totalTimeMs)}</td>
                    </tr>
                    <tr>
                        <th>PG Planning</th>
                        <td>{formatMs(phase.dbPlanningTimeMs)}</td>
                    </tr>
                    <tr>
                        <th>PG Execution</th>
                        <td><strong>{formatMs(phase.dbExecutionTimeMs)}</strong></td>
                    </tr>
                    </tbody>
                </table>

                {phase.runsMs && phase.runsMs.length > 0 && (
                    <p className="muted" style={{ fontSize: '12px', marginBottom: 0 }}>
                        <strong>Прогони (мс):</strong> {phase.runsMs.join(' • ')}
                    </p>
                )}

                {showExplain && phase.explainPlan && phase.explainPlan.length > 0 && (
                    <pre style={{ marginTop: '10px', fontSize: '12px' }}>
                        {phase.explainPlan.join('\n')}
                    </pre>
                )}
            </div>
        );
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

                <p className="muted" style={{ fontSize: '13px', marginBottom: 0 }}>
                    Кожен запуск за один запит тестує виконання з індексом та без індексу (через відкат транзакції), залишаючи БД у стані за замовчуванням.
                </p>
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
                            <th>Індекс</th>
                            <th>Опис</th>
                            <th>Дія</th>
                        </tr>
                        </thead>
                        <tbody>
                        {scenarios.map((s) => (
                            <tr key={s.scenario}>
                                <td><code>{s.scenario}</code></td>
                                <td><span className="badge">{s.tableName}</span></td>
                                <td>
                                    <code>{s.indexName || '—'}</code>
                                    {s.indexType && (
                                        <div className="muted" style={{ fontSize: '12px' }}>{s.indexType}</div>
                                    )}
                                </td>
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

            {/* Зведена порівняльна таблиця результатів (Без індексу vs З індексом) */}
            {results.length > 0 && (
                <section className="card">
                    <h3>Зведене порівняння: Без індексу vs З індексом</h3>
                    <table>
                        <thead>
                        <tr>
                            <th>Сценарій</th>
                            <th>Розмір індексу</th>
                            <th>Без індексу (Avg / PG)</th>
                            <th>З індексом (Avg / PG)</th>
                            <th>Прискорення (Java / PG)</th>
                        </tr>
                        </thead>
                        <tbody>
                        {results.map((r) => (
                            <tr key={r.scenario}>
                                <td>
                                    <strong>{r.scenario}</strong>
                                    <div className="muted" style={{ fontSize: '12px' }}>
                                        {r.tableName} • {r.indexType}
                                    </div>
                                </td>
                                <td>
                                    <strong>{r.indexSizePretty || '—'}</strong>
                                    {r.tableSizePretty && (
                                        <div className="muted" style={{ fontSize: '12px' }}>
                                            Таблиця: {r.tableSizePretty}
                                        </div>
                                    )}
                                </td>
                                <td>
                                    <div>Avg: {formatMs(r.withoutIndex?.avgTimeMs)}</div>
                                    <div className="muted" style={{ fontSize: '12px' }}>
                                        PG: {formatMs(r.withoutIndex?.dbExecutionTimeMs)}
                                    </div>
                                </td>
                                <td>
                                    <div><strong>Avg: {formatMs(r.withIndex?.avgTimeMs)}</strong></div>
                                    <div className="muted" style={{ fontSize: '12px' }}>
                                        PG: <strong>{formatMs(r.withIndex?.dbExecutionTimeMs)}</strong>
                                    </div>
                                </td>
                                <td>
                                    <span className="badge">
                                        {formatSpeedup(r.avgSpeedupFactor)} / PG: {formatSpeedup(r.dbSpeedupFactor)}
                                    </span>
                                </td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                </section>
            )}

            {/* Деталі по кожному виконаному сценарію: обидва результати поруч */}
            {results.map((r) => {
                const hasExplain =
                    (r.withIndex?.explainPlan && r.withIndex.explainPlan.length > 0) ||
                    (r.withoutIndex?.explainPlan && r.withoutIndex.explainPlan.length > 0);
                const isPlanExpanded = Boolean(expandedPlans[r.scenario]);

                return (
                    <section key={r.scenario} className="card">
                        <div className="card-header">
                            <div>
                                <strong>{r.scenario}</strong>{' '}
                                <span className="badge">{r.tableName}</span>{' '}
                                <span className="badge">{r.indexName} ({r.indexSizePretty || '—'})</span>
                            </div>
                            <span className="muted" style={{ fontSize: '13px' }}>
                                Ітерацій: {r.iterations} | Прискорення PG: <strong>{formatSpeedup(r.dbSpeedupFactor)}</strong> |{' '}
                                {r.restoredToDefaultState ? 'Індекс відновлено' : 'Увага: перевірте індекс'}
                            </span>
                        </div>

                        <p className="muted" style={{ marginTop: 0 }}>{r.description}</p>
                        <pre>{r.sql}</pre>

                        <div className="grid-2">
                            {renderPhaseColumn('Без індексу (Rollback)', r.withoutIndex, isPlanExpanded)}
                            {renderPhaseColumn('З індексом (Default)', r.withIndex, isPlanExpanded)}
                        </div>

                        {hasExplain && (
                            <div style={{ marginTop: '8px' }}>
                                <button type="button" onClick={() => togglePlan(r.scenario)}>
                                    {isPlanExpanded
                                        ? 'Сховати EXPLAIN (ANALYZE, BUFFERS) для обох фаз'
                                        : 'Показати EXPLAIN (ANALYZE, BUFFERS) для обох фаз'}
                                </button>
                            </div>
                        )}
                    </section>
                );
            })}
        </div>
    );
};

export default BenchmarksPage;