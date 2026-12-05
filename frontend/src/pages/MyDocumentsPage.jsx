import { useState, useEffect, useCallback, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { DocumentService } from '../api/apiServices';
import { useAuth } from '../context/AuthContext';
import {
    BlockItemView,
    JsonMetadataSection,
} from '../components/DocumentContentView';
import { formatUkDateTime, parseJsonProperties } from '../utils/documentFormatters';

const getStatusBadgeClass = (status) => {
    if (!status) return 'badge';
    const normalized = String(status).toLowerCase();
    if (normalized === 'published' || normalized === 'active') return 'badge badge-success';
    if (normalized === 'draft' || normalized === 'archived') return 'badge badge-warn';
    return 'badge';
};

const MyDocumentsPage = () => {
    const { user } = useAuth();

    const [documents, setDocuments] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    const [filterQuery, setFilterQuery] = useState('');
    const [sortBy, setSortBy] = useState('newest'); // 'newest' | 'title' | 'id'

    const [expandedDocs, setExpandedDocs] = useState({});
    const [blocksByDocId, setBlocksByDocId] = useState({});
    const [loadingBlocksById, setLoadingBlocksById] = useState({});
    const [blocksErrorById, setBlocksErrorById] = useState({});

    const reloadDocuments = useCallback(async () => {
        try {
            setLoading(true);
            setError(null);
            const res = await DocumentService.getMyDocuments();
            setDocuments(res.data || []);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        let active = true;
        const init = async () => {
            try {
                const res = await DocumentService.getMyDocuments();
                if (active) {
                    setDocuments(res.data || []);
                    setError(null);
                }
            } catch (err) {
                if (active) {
                    setError(err.response?.data?.message || err.message);
                }
            } finally {
                if (active) {
                    setLoading(false);
                }
            }
        };
        init();
        return () => {
            active = false;
        };
    }, []);

    const handleTogglePreview = async (documentId) => {
        const willExpand = !expandedDocs[documentId];
        setExpandedDocs((prev) => ({
            ...prev,
            [documentId]: willExpand,
        }));

        if (willExpand && !blocksByDocId[documentId] && !loadingBlocksById[documentId]) {
            try {
                setLoadingBlocksById((prev) => ({ ...prev, [documentId]: true }));
                setBlocksErrorById((prev) => ({ ...prev, [documentId]: null }));
                const res = await DocumentService.getDocumentBlocks(documentId);
                setBlocksByDocId((prev) => ({ ...prev, [documentId]: res.data || [] }));
            } catch (err) {
                setBlocksErrorById((prev) => ({
                    ...prev,
                    [documentId]: err.response?.data?.message || err.message,
                }));
            } finally {
                setLoadingBlocksById((prev) => ({ ...prev, [documentId]: false }));
            }
        }
    };

    const filteredDocuments = useMemo(() => {
        const q = filterQuery.trim().toLowerCase();
        const filtered = q
            ? documents.filter((doc) => {
                  const titleMatch = (doc.title || '').toLowerCase().includes(q);
                  const idMatch = String(doc.documentId || '').includes(q);
                  const propsStr =
                      typeof doc.properties === 'string'
                          ? doc.properties.toLowerCase()
                          : JSON.stringify(doc.properties || '').toLowerCase();
                  return titleMatch || idMatch || propsStr.includes(q);
              })
            : documents;

        const copy = [...filtered];
        if (sortBy === 'title') {
            copy.sort((a, b) => (a.title || '').localeCompare(b.title || '', 'uk'));
        } else if (sortBy === 'id') {
            copy.sort((a, b) => (b.documentId || 0) - (a.documentId || 0));
        } else {
            copy.sort((a, b) => {
                const dateA = a.updatedAt || a.createdAt || '';
                const dateB = b.updatedAt || b.createdAt || '';
                if (dateA !== dateB) return dateB.localeCompare(dateA);
                return (b.documentId || 0) - (a.documentId || 0);
            });
        }
        return copy;
    }, [documents, filterQuery, sortBy]);

    return (
        <div className="page">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: '12px', marginBottom: '16px' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '12px', flexWrap: 'wrap' }}>
                    <h1 style={{ margin: 0 }}>Мої документи</h1>
                    <span className="badge">Усього: {documents.length}</span>
                </div>

                <div className="form-row">
                    <Link to="/documents/new" className="btn-link">
                        + Написати документ
                    </Link>
                    <button type="button" className="btn-secondary" onClick={reloadDocuments} disabled={loading}>
                        {loading ? 'Оновлення...' : 'Оновити список'}
                    </button>
                </div>
            </div>

            <section className="card">
                <div className="muted" style={{ fontSize: '13px', marginBottom: '10px' }}>
                    Автор: <strong>{user?.username || '—'}</strong>
                    {user?.userId && (
                        <>
                            {' '}
                            (<code>{user.userId}</code>)
                        </>
                    )}
                </div>

                <div className="form-row">
                    <input
                        type="text"
                        value={filterQuery}
                        onChange={(e) => setFilterQuery(e.target.value)}
                        placeholder="Фільтр за назвою, ID або JSON-метаданими..."
                    />
                    <select
                        value={sortBy}
                        onChange={(e) => setSortBy(e.target.value)}
                        style={{ maxWidth: '230px' }}
                    >
                        <option value="newest">Спочатку новіші</option>
                        <option value="title">За назвою (А–Я)</option>
                        <option value="id">За ID документа</option>
                    </select>
                </div>
            </section>

            {error && <div className="error">Помилка завантаження документів: {error}</div>}

            {loading ? (
                <div className="card">
                    <p className="muted" style={{ margin: 0 }}>Завантаження ваших документів...</p>
                </div>
            ) : documents.length === 0 ? (
                <div className="card">
                    <p className="muted" style={{ margin: 0 }}>
                        За вашим обліковим записом наразі не закріплено жодного документа (
                        <code>documents.author_id = {user?.userId || '—'}</code>).
                    </p>
                </div>
            ) : filteredDocuments.length === 0 ? (
                <div className="card">
                    <p className="muted" style={{ margin: 0 }}>
                        За фільтром «{filterQuery}» документів не знайдено.
                    </p>
                </div>
            ) : (
                filteredDocuments.map((doc) => {
                    const docId = doc.documentId;
                    const isExpanded = Boolean(expandedDocs[docId]);
                    const blocks = blocksByDocId[docId] || [];
                    const isLoadingBlocks = Boolean(loadingBlocksById[docId]);
                    const blocksError = blocksErrorById[docId];
                    const propsObj = parseJsonProperties(doc.properties);
                    const statusValue = propsObj?.status;

                    return (
                        <section key={docId} className="card">
                            <div className="card-header" style={{ flexWrap: 'wrap', gap: '10px' }}>
                                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                                    <span className="badge">#{docId}</span>
                                    <Link
                                        to={`/documents/${docId}`}
                                        style={{
                                            fontSize: '18px',
                                            fontWeight: 600,
                                            color: '#111827',
                                            textDecoration: 'none',
                                        }}
                                    >
                                        {doc.title || `Документ #${docId}`}
                                    </Link>
                                    {statusValue && (
                                        <span className={getStatusBadgeClass(statusValue)}>
                                            {String(statusValue)}
                                        </span>
                                    )}
                                </div>

                                <div className="form-row">
                                    <button
                                        type="button"
                                        className="btn-secondary"
                                        onClick={() => handleTogglePreview(docId)}
                                    >
                                        {isExpanded ? 'Сховати вміст' : 'Переглянути вміст'}
                                    </button>
                                    <Link to={`/documents/${docId}`} className="btn-link">
                                        Відкрити картку →
                                    </Link>
                                </div>
                            </div>

                            <div className="muted" style={{ fontSize: '13px' }}>
                                Категорія ID: <strong>{doc.categoryId ?? '—'}</strong>
                                {' | '}
                                Створено: {formatUkDateTime(doc.createdAt)}
                                {doc.updatedAt && ` | Оновлено: ${formatUkDateTime(doc.updatedAt)}`}
                            </div>

                            {isExpanded && (
                                <div className="benchmark-section">
                                    {doc.properties && (
                                        <div style={{ marginBottom: '12px' }}>
                                            <JsonMetadataSection properties={doc.properties} compact />
                                        </div>
                                    )}

                                    <div className="muted" style={{ fontSize: '12px', marginBottom: '6px' }}>
                                        <strong>Блоки вмісту документа:</strong>
                                    </div>

                                    {isLoadingBlocks ? (
                                        <p className="muted" style={{ margin: 0 }}>Завантаження вмісту документа...</p>
                                    ) : blocksError ? (
                                        <div className="error" style={{ marginBottom: 0 }}>
                                            Помилка завантаження блоків: {blocksError}
                                        </div>
                                    ) : blocks.length === 0 ? (
                                        <p className="muted" style={{ margin: 0 }}>У цьому документі блоки вмісту відсутні.</p>
                                    ) : (
                                        blocks.map((block) => (
                                            <BlockItemView key={block.blockId} block={block} />
                                        ))
                                    )}
                                </div>
                            )}
                        </section>
                    );
                })
            )}
        </div>
    );
};

export default MyDocumentsPage;
