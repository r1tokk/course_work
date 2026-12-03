import { useState, useEffect } from 'react';
import { BenchmarkService } from '../api/apiServices';

const buildExportTimestamp = () => {
    const now = new Date();
    const pad = (n) => String(n).padStart(2, '0');
    return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}_${pad(
        now.getHours()
    )}-${pad(now.getMinutes())}-${pad(now.getSeconds())}`;
};

const escapeCsvCell = (value) => {
    if (value === null || value === undefined) return '';
    const str = String(value);
    if (/[",;\n\r]/.test(str)) {
        return `"${str.replace(/"/g, '""')}"`;
    }
    return str;
};

const triggerBrowserDownload = (content, mimeType, filename) => {
    const blob = new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
};

const BenchmarksPage = ({ embedded = false }) => {
    const [scenarios, setScenarios] = useState([]);
    const [selectedScenario, setSelectedScenario] = useState('COMPOSITE_BTREE');
    const [iterations, setIterations] = useState(5);
    const [writeRows, setWriteRows] = useState(500);
    const [mode, setMode] = useState('BOTH');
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

    const formatFactor = (factor) => (factor == null ? '—' : `${factor}x`);

    const formatOverhead = (percent) => {
        if (percent == null) return '—';
        const sign = percent > 0 ? '+' : '';
        return `${sign}${percent}%`;
    };

    const getReadResult = (r) => {
        if (r.readTest) return r.readTest;
        if (r.withIndex || r.withoutIndex) {
            return {
                operationType: 'READ',
                description: r.description,
                sql: r.readSql || r.sql,
                withoutIndex: r.withoutIndex,
                withIndex: r.withIndex,
                avgSpeedupFactor: r.avgSpeedupFactor,
                dbSpeedupFactor: r.dbSpeedupFactor,
            };
        }
        return null;
    };

    const getWriteResult = (r) => {
        if (r.writeTest) return r.writeTest;
        if (r.writeWithIndex || r.writeWithoutIndex) {
            return {
                operationType: 'WRITE',
                description: r.writeDescription,
                sql: r.writeSql,
                writeRows: r.writeRows,
                withoutIndex: r.writeWithoutIndex,
                withIndex: r.writeWithIndex,
                avgSlowdownFactor: r.writeAvgSlowdownFactor,
                dbSlowdownFactor: r.writeDbSlowdownFactor,
                avgOverheadPercent: r.writeAvgOverheadPercent,
                dbOverheadPercent: r.writeDbOverheadPercent,
            };
        }
        return null;
    };

    const handleExportJson = () => {
        if (results.length === 0) return;
        const payload = {
            exportedAt: new Date().toISOString(),
            parameters: {
                mode,
                iterations: Number(iterations) || 5,
                writeRows: Number(writeRows) || 500,
                includeExplain,
            },
            totalScenarios: results.length,
            results,
        };
        triggerBrowserDownload(
            JSON.stringify(payload, null, 2),
            'application/json;charset=utf-8;',
            `benchmark-results-${buildExportTimestamp()}.json`
        );
    };

    const handleExportCsv = () => {
        if (results.length === 0) return;

        const headers = [
            'Сценарій',
            'Таблиця',
            'Індекс',
            'Тип індексу',
            'Розмір індексу',
            'Розмір індексу (байти)',
            'Розмір таблиці',
            'Режим',
            'Ітерацій',
            'Рядків запису',
            'READ: Рядків',
            'READ Без індексу Avg (мс)',
            'READ Без індексу PG Exec (мс)',
            'READ З індексом Avg (мс)',
            'READ З індексом PG Exec (мс)',
            'READ Прискорення Java (x)',
            'READ Прискорення PG (x)',
            'WRITE: Змінено рядків',
            'WRITE Без індексу Avg (мс)',
            'WRITE Без індексу PG Exec (мс)',
            'WRITE З індексом Avg (мс)',
            'WRITE З індексом PG Exec (мс)',
            'WRITE Уповільнення Java (x)',
            'WRITE Уповільнення PG (x)',
            'WRITE Overhead Java (%)',
            'WRITE Overhead PG (%)',
            'READ SQL',
            'WRITE SQL',
            'READ EXPLAIN (Без індексу)',
            'READ EXPLAIN (З індексом)',
            'WRITE EXPLAIN (Без індексу)',
            'WRITE EXPLAIN (З індексом)',
        ];

        const rows = results.map((r) => {
            const readRes = getReadResult(r);
            const writeRes = getWriteResult(r);
            return [
                r.scenario,
                r.tableName,
                r.indexName,
                r.indexType,
                r.indexSizePretty,
                r.indexSizeBytes,
                r.tableSizePretty,
                r.mode,
                r.iterations,
                r.writeRows,
                readRes?.withIndex?.rowsMatched ?? readRes?.withoutIndex?.rowsMatched ?? '',
                readRes?.withoutIndex?.avgTimeMs ?? '',
                readRes?.withoutIndex?.dbExecutionTimeMs ?? '',
                readRes?.withIndex?.avgTimeMs ?? '',
                readRes?.withIndex?.dbExecutionTimeMs ?? '',
                readRes?.avgSpeedupFactor ?? '',
                readRes?.dbSpeedupFactor ?? '',
                writeRes?.withIndex?.rowsMatched ?? writeRes?.withoutIndex?.rowsMatched ?? '',
                writeRes?.withoutIndex?.avgTimeMs ?? '',
                writeRes?.withoutIndex?.dbExecutionTimeMs ?? '',
                writeRes?.withIndex?.avgTimeMs ?? '',
                writeRes?.withIndex?.dbExecutionTimeMs ?? '',
                writeRes?.avgSlowdownFactor ?? '',
                writeRes?.dbSlowdownFactor ?? '',
                writeRes?.avgOverheadPercent ?? '',
                writeRes?.dbOverheadPercent ?? '',
                readRes?.sql ?? r.readSql ?? r.sql ?? '',
                writeRes?.sql ?? r.writeSql ?? '',
                readRes?.withoutIndex?.explainPlan?.join('\n') ?? '',
                readRes?.withIndex?.explainPlan?.join('\n') ?? '',
                writeRes?.withoutIndex?.explainPlan?.join('\n') ?? '',
                writeRes?.withIndex?.explainPlan?.join('\n') ?? '',
            ];
        });

        const csvLines = [
            headers.map(escapeCsvCell).join(','),
            ...rows.map((row) => row.map(escapeCsvCell).join(',')),
        ];

        // UTF-8 BOM забезпечує коректне відкриття кирилиці в Excel та LibreOffice Calc
        triggerBrowserDownload(
            '\uFEFF' + csvLines.join('\r\n'),
            'text/csv;charset=utf-8;',
            `benchmark-results-${buildExportTimestamp()}.csv`
        );
    };

    const buildParams = (scenarioName, useCustomParams) => {
        const params = {
            iterations: Number(iterations) || 5,
            writeRows: Number(writeRows) || 500,
            mode,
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
            const res = await BenchmarkService.runAll({
                iterations: Number(iterations) || 5,
                writeRows: Number(writeRows) || 500,
                mode,
                includeExplain,
            });
            setResults(res.data);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoadingAll(false);
        }
    };

    const togglePlan = (planKey) => {
        setExpandedPlans((prev) => ({
            ...prev,
            [planKey]: !prev[planKey],
        }));
    };

    const renderPhaseColumn = (title, phase, showExplain, rowsLabel = 'Рядків') => {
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
                    <span className="badge">{rowsLabel}: {phase.rowsMatched}</span>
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

    const renderOperationBlock = (scenarioName, opResult, isWrite) => {
        if (!opResult) return null;

        const planKey = `${scenarioName}:${isWrite ? 'write' : 'read'}`;
        const isPlanExpanded = Boolean(expandedPlans[planKey]);
        const hasExplain =
            (opResult.withIndex?.explainPlan && opResult.withIndex.explainPlan.length > 0) ||
            (opResult.withoutIndex?.explainPlan && opResult.withoutIndex.explainPlan.length > 0);

        return (
            <div className="benchmark-section">
                <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                    <div>
                        <span className={`badge ${isWrite ? 'badge-warn' : 'badge-success'}`}>
                            {isWrite ? 'WRITE (INSERT / UPDATE)' : 'READ (SELECT)'}
                        </span>{' '}
                        <strong>{opResult.description}</strong>
                        {isWrite && opResult.writeRows != null && (
                            <span className="muted" style={{ fontSize: '13px', marginLeft: '8px' }}>
                                ({opResult.writeRows} рядків / ітерацію)
                            </span>
                        )}
                    </div>

                    <div className="muted" style={{ fontSize: '13px' }}>
                        {isWrite ? (
                            <>
                                Уповільнення Java: <strong>{formatFactor(opResult.avgSlowdownFactor)}</strong> (
                                {formatOverhead(opResult.avgOverheadPercent)}) | PG:{' '}
                                <strong>{formatFactor(opResult.dbSlowdownFactor)}</strong> (
                                {formatOverhead(opResult.dbOverheadPercent)})
                            </>
                        ) : (
                            <>
                                Прискорення Java: <strong>{formatFactor(opResult.avgSpeedupFactor)}</strong> | PG:{' '}
                                <strong>{formatFactor(opResult.dbSpeedupFactor)}</strong>
                            </>
                        )}
                    </div>
                </div>

                {opResult.sql && <pre>{opResult.sql}</pre>}

                <div className="grid-2">
                    {renderPhaseColumn(
                        isWrite ? 'Без індексу (Savepoint + Rollback)' : 'Без індексу (Rollback)',
                        opResult.withoutIndex,
                        isPlanExpanded,
                        isWrite ? 'Змінено рядків' : 'Знайдено рядків'
                    )}
                    {renderPhaseColumn(
                        isWrite ? 'З індексом (Savepoint + Rollback)' : 'З індексом (Default)',
                        opResult.withIndex,
                        isPlanExpanded,
                        isWrite ? 'Змінено рядків' : 'Знайдено рядків'
                    )}
                </div>

                {hasExplain && (
                    <div style={{ marginTop: '8px' }}>
                        <button type="button" onClick={() => togglePlan(planKey)}>
                            {isPlanExpanded
                                ? `Сховати EXPLAIN (ANALYZE, BUFFERS) для ${isWrite ? 'запису' : 'читання'}`
                                : `Показати EXPLAIN (ANALYZE, BUFFERS) для ${isWrite ? 'запису' : 'читання'}`}
                        </button>
                    </div>
                )}
            </div>
        );
    };

    const isBusy = loadingAll || runningScenario !== null;

    return (
        <div className={embedded ? '' : 'page'}>
            {!embedded && <h1>Бенчмаркінг запитів БД (Читання та Запис)</h1>}

            {/* Глобальні налаштування запуску */}
            <section className="card">
                <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                    <h3 style={{ margin: 0 }}>Загальні параметри</h3>
                    {results.length > 0 && (
                        <div className="form-row">
                            <button type="button" onClick={handleExportJson} disabled={isBusy}>
                                Експорт JSON
                            </button>
                            <button type="button" onClick={handleExportCsv} disabled={isBusy}>
                                Експорт CSV
                            </button>
                            <button
                                type="button"
                                className="btn-secondary"
                                onClick={() => setResults([])}
                                disabled={isBusy}
                            >
                                Очистити результати
                            </button>
                        </div>
                    )}
                </div>

                <div className="form-row">
                    <label style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        Режим:
                        <select
                            value={mode}
                            onChange={(e) => setMode(e.target.value)}
                            disabled={isBusy}
                            style={{ width: '230px', flex: 'none' }}
                        >
                            <option value="BOTH">Читання + Запис (Обидва)</option>
                            <option value="READ">Тільки читання (SELECT)</option>
                            <option value="WRITE">Тільки запис (INSERT / UPDATE)</option>
                        </select>
                    </label>

                    <label style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        Ітерацій (1–50):
                        <input
                            type="number"
                            min="1"
                            max="50"
                            value={iterations}
                            onChange={(e) => setIterations(e.target.value)}
                            disabled={isBusy}
                            style={{ width: '85px', flex: 'none' }}
                        />
                    </label>

                    <label style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        Рядків запису (1–5000):
                        <input
                            type="number"
                            min="1"
                            max="5000"
                            value={writeRows}
                            onChange={(e) => setWriteRows(e.target.value)}
                            disabled={isBusy || mode === 'READ'}
                            style={{ width: '105px', flex: 'none' }}
                        />
                    </label>

                    <label style={{ display: 'flex', alignItems: 'center', gap: '6px', cursor: 'pointer' }}>
                        <input
                            type="checkbox"
                            checked={includeExplain}
                            onChange={(e) => setIncludeExplain(e.target.checked)}
                            disabled={isBusy}
                            style={{ flex: 'none' }}
                        />
                        EXPLAIN (ANALYZE, BUFFERS)
                    </label>

                    <button type="button" onClick={handleRunAll} disabled={isBusy}>
                        {loadingAll ? 'Виконання всіх сценаріїв...' : 'Запустити всі сценарії'}
                    </button>
                </div>

                <p className="muted" style={{ fontSize: '13px', marginBottom: 0 }}>
                    Кожен запуск вимірює продуктивність читання (SELECT) та накладні витрати індексу під час запису
                    (INSERT / UPDATE) з індексом та без нього. Усі зміни даних та тимчасове видалення індексу
                    ізольовані через SAVEPOINT і відкат транзакції (ROLLBACK), а значення sequence відновлюються.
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
                            <th>Опис (Читання та Запис)</th>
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
                                <td>
                                    <div><strong>Читання:</strong> {s.description}</div>
                                    {s.writeDescription && (
                                        <div className="muted" style={{ fontSize: '12px', marginTop: '3px' }}>
                                            <strong>Запис:</strong> {s.writeDescription}
                                        </div>
                                    )}
                                </td>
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

            {/* Зведена порівняльна таблиця результатів (Читання vs Запис) */}
            {results.length > 0 && (
                <section className="card">
                    <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                        <h3 style={{ margin: 0 }}>
                            Зведене порівняння: Читання vs Запис (Без індексу → З індексом)
                        </h3>
                        <div className="form-row">
                            <button type="button" className="btn-sm" onClick={handleExportJson} disabled={isBusy}>
                                Експорт результатів (JSON)
                            </button>
                            <button type="button" className="btn-sm" onClick={handleExportCsv} disabled={isBusy}>
                                Експорт результатів (CSV)
                            </button>
                        </div>
                    </div>

                    <table>
                        <thead>
                        <tr>
                            <th>Сценарій</th>
                            <th>Розмір індексу</th>
                            <th>Читання: Без → З індексом</th>
                            <th>Прискорення читання</th>
                            <th>Запис: Без → З індексом</th>
                            <th>Накладні витрати запису</th>
                        </tr>
                        </thead>
                        <tbody>
                        {results.map((r) => {
                            const readRes = getReadResult(r);
                            const writeRes = getWriteResult(r);
                            const writeOverhead = writeRes?.dbOverheadPercent ?? writeRes?.avgOverheadPercent;
                            const isHighWriteOverhead = writeOverhead != null && writeOverhead > 10;
                            const readSpeedup = readRes?.dbSpeedupFactor ?? readRes?.avgSpeedupFactor;
                            const isGoodReadSpeedup = readSpeedup != null && readSpeedup >= 1.2;

                            return (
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
                                        {readRes ? (
                                            <>
                                                <div>
                                                    Avg: {formatMs(readRes.withoutIndex?.avgTimeMs)} →{' '}
                                                    <strong>{formatMs(readRes.withIndex?.avgTimeMs)}</strong>
                                                </div>
                                                <div className="muted" style={{ fontSize: '12px' }}>
                                                    PG: {formatMs(readRes.withoutIndex?.dbExecutionTimeMs)} →{' '}
                                                    <strong>{formatMs(readRes.withIndex?.dbExecutionTimeMs)}</strong>
                                                </div>
                                            </>
                                        ) : (
                                            <span className="muted">—</span>
                                        )}
                                    </td>
                                    <td>
                                        {readRes ? (
                                            <span className={`badge ${isGoodReadSpeedup ? 'badge-success' : ''}`}>
                                                {formatFactor(readRes.avgSpeedupFactor)} / PG:{' '}
                                                {formatFactor(readRes.dbSpeedupFactor)}
                                            </span>
                                        ) : (
                                            <span className="muted">—</span>
                                        )}
                                    </td>
                                    <td>
                                        {writeRes ? (
                                            <>
                                                <div>
                                                    Avg: {formatMs(writeRes.withoutIndex?.avgTimeMs)} →{' '}
                                                    <strong>{formatMs(writeRes.withIndex?.avgTimeMs)}</strong>
                                                </div>
                                                <div className="muted" style={{ fontSize: '12px' }}>
                                                    PG: {formatMs(writeRes.withoutIndex?.dbExecutionTimeMs)} →{' '}
                                                    <strong>{formatMs(writeRes.withIndex?.dbExecutionTimeMs)}</strong>
                                                </div>
                                            </>
                                        ) : (
                                            <span className="muted">—</span>
                                        )}
                                    </td>
                                    <td>
                                        {writeRes ? (
                                            <span className={`badge ${isHighWriteOverhead ? 'badge-warn' : ''}`}>
                                                {formatOverhead(writeRes.avgOverheadPercent)} (
                                                {formatFactor(writeRes.avgSlowdownFactor)}) / PG:{' '}
                                                {formatOverhead(writeRes.dbOverheadPercent)}
                                            </span>
                                        ) : (
                                            <span className="muted">—</span>
                                        )}
                                    </td>
                                </tr>
                            );
                        })}
                        </tbody>
                    </table>
                </section>
            )}

            {/* Деталі по кожному виконаному сценарію: Читання та Запис */}
            {results.map((r) => {
                const readRes = getReadResult(r);
                const writeRes = getWriteResult(r);

                return (
                    <section key={r.scenario} className="card">
                        <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                            <div>
                                <strong>{r.scenario}</strong>{' '}
                                <span className="badge">{r.tableName}</span>{' '}
                                <span className="badge">{r.indexName} ({r.indexSizePretty || '—'})</span>
                            </div>
                            <span className="muted" style={{ fontSize: '13px' }}>
                                Ітерацій: {r.iterations}
                                {writeRes && r.writeRows ? ` | Пакет запису: ${r.writeRows} рядків` : ''}
                                {' | '}
                                {r.restoredToDefaultState ? 'Індекс і дані відновлено' : 'Увага: перевірте індекс'}
                            </span>
                        </div>

                        {renderOperationBlock(r.scenario, readRes, false)}
                        {renderOperationBlock(r.scenario, writeRes, true)}
                    </section>
                );
            })}
        </div>
    );
};

export default BenchmarksPage;
