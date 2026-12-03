import { useState } from 'react';
import { Link } from 'react-router-dom';
import { SearchService, DocumentService } from '../api/apiServices';
import { BlockItemView, JsonMetadataSection } from '../components/DocumentContentView';

const JSONB_PRESETS = [
    { label: 'Опубліковані', json: '{"status": "published"}', status: 'published', priority: '', version: '' },
    { label: 'Чернетки', json: '{"status": "draft"}', status: 'draft', priority: '', version: '' },
    { label: 'Архівні', json: '{"status": "archived"}', status: 'archived', priority: '', version: '' },
    { label: 'Пріоритет: 1', json: '{"priority": 1}', status: '', priority: '1', version: '' },
    { label: 'Пріоритет: high', json: '{"priority": "high"}', status: '', priority: 'high', version: '' },
    { label: 'Версія: 1', json: '{"version": 1}', status: '', priority: '', version: '1' },
    {
        label: 'Опубліковані + Пріоритет 1',
        json: '{"status": "published", "priority": 1}',
        status: 'published',
        priority: '1',
        version: '',
    },
];

const parseSmartValue = (raw) => {
    const trimmed = String(raw).trim();
    if (/^-?\d+$/.test(trimmed)) {
        return Number(trimmed);
    }
    return trimmed;
};

const buildJsonFilterString = (statusVal, priorityVal, versionVal) => {
    const obj = {};
    if (statusVal) obj.status = statusVal;
    if (priorityVal) obj.priority = parseSmartValue(priorityVal);
    if (versionVal) obj.version = parseSmartValue(versionVal);
    return Object.keys(obj).length > 0 ? JSON.stringify(obj) : '';
};

const SearchPage = () => {
    const [mode, setMode] = useState('text'); // 'text' | 'meta'
    const [query, setQuery] = useState('');
    const [userId, setUserId] = useState('');

    // Поля конструктора JSONB
    const [metaStatus, setMetaStatus] = useState('published');
    const [metaPriority, setMetaPriority] = useState('');
    const [metaVersion, setMetaVersion] = useState('');

    const [results, setResults] = useState([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const handleSwitchMode = (nextMode) => {
        setMode(nextMode);
        setResults([]);
        setError(null);
        if (nextMode === 'meta') {
            setMetaStatus('published');
            setMetaPriority('');
            setMetaVersion('');
            setQuery('{"status": "published"}');
        } else {
            setQuery('');
        }
    };

    const handleBuilderChange = (nextStatus, nextPriority, nextVersion) => {
        setMetaStatus(nextStatus);
        setMetaPriority(nextPriority);
        setMetaVersion(nextVersion);
        const built = buildJsonFilterString(nextStatus, nextPriority, nextVersion);
        setQuery(built);
    };

    const handleApplyPreset = (preset) => {
        setMetaStatus(preset.status);
        setMetaPriority(preset.priority);
        setMetaVersion(preset.version);
        setQuery(preset.json);
        setError(null);
    };

    const handleResetBuilder = () => {
        setMetaStatus('');
        setMetaPriority('');
        setMetaVersion('');
        setQuery('{}');
        setError(null);
    };

    const handleSearch = async (e) => {
        e.preventDefault();
        if (!query.trim()) return;

        if (mode === 'meta') {
            try {
                JSON.parse(query);
            } catch {
                setError('Невалідний формат JSON у полі запиту. Скористайтеся конструктором або пресетами вище.');
                return;
            }
        }

        try {
            setLoading(true);
            setError(null);
            if (mode === 'text') {
                const res = await SearchService.search(query, userId.trim() || null);
                setResults(res.data);
            } else {
                const res = await DocumentService.searchByMetadata(query);
                setResults(res.data);
            }
        } catch (err) {
            setError(err.response?.data?.message || err.message);
            setResults([]);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="page">
            <h1>Пошук по базі знань</h1>

            <div className="tabs">
                <button
                    type="button"
                    className={mode === 'text' ? 'active' : ''}
                    onClick={() => handleSwitchMode('text')}
                >
                    Пошук по тексту (Blocks)
                </button>
                <button
                    type="button"
                    className={mode === 'meta' ? 'active' : ''}
                    onClick={() => handleSwitchMode('meta')}
                >
                    Пошук за JSONB-метаданими
                </button>
            </div>

            {mode === 'meta' && (
                <section className="card">
                    <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                        <h3 style={{ margin: 0 }}>Конструктор JSONB-запиту</h3>
                        <button type="button" className="btn-secondary btn-sm" onClick={handleResetBuilder}>
                            Скинути фільтри
                        </button>
                    </div>

                    <div className="form-row">
                        <label style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                            Статус:
                            <select
                                value={metaStatus}
                                onChange={(e) => handleBuilderChange(e.target.value, metaPriority, metaVersion)}
                                style={{ flex: 'none', width: '165px' }}
                            >
                                <option value="">Будь-який</option>
                                <option value="published">published</option>
                                <option value="draft">draft</option>
                                <option value="archived">archived</option>
                                <option value="review">review</option>
                            </select>
                        </label>

                        <label style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                            Пріоритет:
                            <select
                                value={metaPriority}
                                onChange={(e) => handleBuilderChange(metaStatus, e.target.value, metaVersion)}
                                style={{ flex: 'none', width: '155px' }}
                            >
                                <option value="">Будь-який</option>
                                <option value="1">1</option>
                                <option value="2">2</option>
                                <option value="3">3</option>
                                <option value="4">4</option>
                                <option value="5">5</option>
                                <option value="high">high</option>
                                <option value="medium">medium</option>
                                <option value="low">low</option>
                            </select>
                        </label>

                        <label style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                            Версія:
                            <select
                                value={metaVersion}
                                onChange={(e) => handleBuilderChange(metaStatus, metaPriority, e.target.value)}
                                style={{ flex: 'none', width: '140px' }}
                            >
                                <option value="">Будь-яка</option>
                                <option value="1">1</option>
                                <option value="2">2</option>
                                <option value="3">3</option>
                                <option value="4">4</option>
                                <option value="5">5</option>
                            </select>
                        </label>
                    </div>

                    <div className="preset-chips">
                        {JSONB_PRESETS.map((preset) => (
                            <button
                                key={preset.label}
                                type="button"
                                className={`chip-btn ${query === preset.json ? 'active' : ''}`}
                                onClick={() => handleApplyPreset(preset)}
                            >
                                {preset.label}
                            </button>
                        ))}
                    </div>
                </section>
            )}

            <form onSubmit={handleSearch} className="form-row" style={{ marginBottom: '16px' }}>
                <input
                    type="text"
                    value={query}
                    onChange={(e) => setQuery(e.target.value)}
                    placeholder={mode === 'text' ? 'Введіть ключові слова...' : '{"status": "published"}'}
                />
                {mode === 'text' && (
                    <input
                        type="text"
                        value={userId}
                        onChange={(e) => setUserId(e.target.value)}
                        placeholder="User UUID (необов’язково)"
                    />
                )}
                <button type="submit" disabled={loading}>
                    {loading ? 'Пошук...' : 'Знайти'}
                </button>
            </form>

            {error && <div className="error">Помилка: {error}</div>}

            <div className="results">
                {results.length === 0 && !loading && <p className="muted">Результатів немає</p>}
                {mode === 'text' ? (
                    results.map((block) => (
                        <div key={block.blockId} className="card">
                            <div className="card-header">
                                <span>
                                    Блок #{block.blockId} <small className="muted">({block.blockType})</small>
                                </span>
                                <Link to={`/documents/${block.documentId}`}>
                                    Відкрити документ #{block.documentId} →
                                </Link>
                            </div>
                            <BlockItemView block={block} />
                        </div>
                    ))
                ) : (
                    results.map((doc) => (
                        <div key={doc.documentId} className="card">
                            <div className="card-header">
                                <strong>{doc.title || `Документ #${doc.documentId}`}</strong>
                                <Link to={`/documents/${doc.documentId}`} className="btn-link btn-sm">
                                    Відкрити →
                                </Link>
                            </div>
                            <div className="muted" style={{ fontSize: '13px', marginBottom: '4px' }}>
                                Документ #{doc.documentId} | Категорія ID: {doc.categoryId ?? '—'} | Автор:{' '}
                                {doc.authorId ?? '—'}
                            </div>
                            {doc.properties && <JsonMetadataSection properties={doc.properties} compact />}
                        </div>
                    ))
                )}
            </div>
        </div>
    );
};

export default SearchPage;
