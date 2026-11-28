import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { SearchService, DocumentService } from '../api/apiServices';

const SearchPage = () => {
    const [mode, setMode] = useState('text'); // 'text' | 'meta'
    const [query, setQuery] = useState('');
    const [userId, setUserId] = useState('');
    const [results, setResults] = useState([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const handleSearch = async (e) => {
        e.preventDefault();
        if (!query.trim()) return;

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

    const formatJsonProperties = (propsString) => {
        if (!propsString) return null;
        try {
            const parsed = typeof propsString === 'string' ? JSON.parse(propsString) : propsString;
            return JSON.stringify(parsed, null, 2);
        } catch {
            return propsString;
        }
    };

    return (
        <div className="page">
            <h1>Пошук по базі знань</h1>

            <div className="tabs">
                <button
                    className={mode === 'text' ? 'active' : ''}
                    onClick={() => { setMode('text'); setResults([]); setQuery(''); }}
                >
                    Пошук по тексту (Blocks)
                </button>
                <button
                    className={mode === 'meta' ? 'active' : ''}
                    onClick={() => { setMode('meta'); setResults([]); setQuery('{"status": "published"}'); }}
                >
                    Пошук за JSON-метаданими
                </button>
            </div>

            <form onSubmit={handleSearch} className="form-row">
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
                        placeholder="User UUID (необов'язково)"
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
                            <p>{block.content}</p>
                        </div>
                    ))
                ) : (
                    results.map((doc) => (
                        <div key={doc.documentId} className="card">
                            <div className="card-header">
                                <strong>{doc.title || `Документ #${doc.documentId}`}</strong>
                                <Link to={`/documents/${doc.documentId}`}>Відкрити →</Link>
                            </div>
                            <div className="muted" style={{ fontSize: '13px', marginBottom: '8px' }}>
                                Категорія ID: {doc.categoryId ?? '—'} | Автор: {doc.authorId ?? '—'}
                            </div>
                            {doc.properties && <pre>{formatJsonProperties(doc.properties)}</pre>}
                        </div>
                    ))
                )}
            </div>
        </div>
    );
};

export default SearchPage;