import { useState, useEffect, useCallback, useMemo } from 'react';
import { useParams, Link } from 'react-router-dom';
import {
    DocumentService,
    TagService,
    AttachmentService,
    DocumentLinkService,
    AuditLogService,
} from '../api/apiServices';
import {
    BlockItemView,
    JsonMetadataSection,
} from '../components/DocumentContentView';
import { formatUkDateTime } from '../utils/documentFormatters';
import { useAuth } from '../context/AuthContext';

const formatBytes = (bytes) => {
    if (bytes == null) return '—';
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
};

const getActionBadgeClass = (action) => {
    if (!action) return 'badge';
    const upper = String(action).toUpperCase();
    if (upper.includes('CREATE') || upper.includes('INSERT') || upper.includes('PUBLISH')) {
        return 'badge badge-success';
    }
    if (upper.includes('DELETE') || upper.includes('REMOVE') || upper.includes('ARCHIVE')) {
        return 'badge badge-warn';
    }
    return 'badge';
};

const DocumentPage = () => {
    const { id } = useParams();
    const { user, isAdmin } = useAuth();
    const [activeTab, setActiveTab] = useState('content'); // 'content' | 'changes'

    const [doc, setDoc] = useState(null);
    const [blocks, setBlocks] = useState([]);
    const [docTags, setDocTags] = useState([]);
    const [allTags, setAllTags] = useState([]);
    const [attachments, setAttachments] = useState([]);
    const [pdfsOnly, setPdfsOnly] = useState(false);
    const [incomingLinks, setIncomingLinks] = useState([]);
    const [outgoingLinks, setOutgoingLinks] = useState([]);

    const [auditLogs, setAuditLogs] = useState([]);
    const [loadingLogs, setLoadingLogs] = useState(false);
    const [logsError, setLogsError] = useState(null);
    const [actionFilter, setActionFilter] = useState('ALL');

    const [selectedTagId, setSelectedTagId] = useState('');
    const [targetDocId, setTargetDocId] = useState('');
    const [linkType, setLinkType] = useState('RELATED');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    const reloadDocumentData = useCallback(async () => {
        if (!id) return;
        try {
            setLoading(true);
            setError(null);
            const [docRes, blocksRes, docTagsRes, allTagsRes, attRes, inRes, outRes, logsRes] =
                await Promise.all([
                    DocumentService.getDocument(id),
                    DocumentService.getDocumentBlocks(id),
                    TagService.getTagsForDocument(id),
                    TagService.getAllTags(),
                    pdfsOnly
                        ? AttachmentService.getPdfsForDocument(id)
                        : AttachmentService.getForDocument(id),
                    DocumentLinkService.getIncoming(id),
                    DocumentLinkService.getOutgoing(id),
                    AuditLogService.getForDocument(id),
                ]);

            setDoc(docRes.data);
            setBlocks(blocksRes.data);
            setDocTags(docTagsRes.data);
            setAllTags(allTagsRes.data);
            setAttachments(attRes.data);
            setIncomingLinks(inRes.data);
            setOutgoingLinks(outRes.data);
            setAuditLogs(logsRes.data || []);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoading(false);
        }
    }, [id, pdfsOnly]);

    const reloadAuditLogsOnly = useCallback(async () => {
        if (!id) return;
        try {
            setLoadingLogs(true);
            setLogsError(null);
            const res = await AuditLogService.getForDocument(id);
            setAuditLogs(res.data || []);
        } catch (err) {
            setLogsError(err.response?.data?.message || err.message);
        } finally {
            setLoadingLogs(false);
        }
    }, [id]);

    useEffect(() => {
        if (!id) return undefined;
        let active = true;

        const init = async () => {
            try {
                const [docRes, blocksRes, docTagsRes, allTagsRes, attRes, inRes, outRes, logsRes] =
                    await Promise.all([
                        DocumentService.getDocument(id),
                        DocumentService.getDocumentBlocks(id),
                        TagService.getTagsForDocument(id),
                        TagService.getAllTags(),
                        pdfsOnly
                            ? AttachmentService.getPdfsForDocument(id)
                            : AttachmentService.getForDocument(id),
                        DocumentLinkService.getIncoming(id),
                        DocumentLinkService.getOutgoing(id),
                        AuditLogService.getForDocument(id),
                    ]);

                if (!active) return;
                setDoc(docRes.data);
                setBlocks(blocksRes.data);
                setDocTags(docTagsRes.data);
                setAllTags(allTagsRes.data);
                setAttachments(attRes.data);
                setIncomingLinks(inRes.data);
                setOutgoingLinks(outRes.data);
                setAuditLogs(logsRes.data || []);
                setError(null);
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
    }, [id, pdfsOnly]);

    const tagMap = useMemo(() => {
        const map = {};
        allTags.forEach((t) => {
            map[t.tagId] = t.name;
        });
        return map;
    }, [allTags]);

    const assignedTagIds = useMemo(() => new Set(docTags.map((dt) => dt.tagId)), [docTags]);
    const availableTags = useMemo(
        () => allTags.filter((t) => !assignedTagIds.has(t.tagId)),
        [allTags, assignedTagIds]
    );

    const distinctActions = useMemo(() => {
        const set = new Set();
        auditLogs.forEach((log) => {
            if (log.action) set.add(log.action);
        });
        return Array.from(set);
    }, [auditLogs]);

    const filteredLogs = useMemo(() => {
        if (actionFilter === 'ALL') return auditLogs;
        return auditLogs.filter((log) => log.action === actionFilter);
    }, [auditLogs, actionFilter]);

    const handleAssignTag = async (e) => {
        e.preventDefault();
        if (!selectedTagId) return;
        try {
            await TagService.assignTag(id, selectedTagId);
            setSelectedTagId('');
            reloadDocumentData();
        } catch (err) {
            alert('Помилка додавання тегу: ' + (err.response?.data?.message || err.message));
        }
    };

    const handleCreateLink = async (e) => {
        e.preventDefault();
        if (!targetDocId || !linkType) return;
        try {
            await DocumentLinkService.createLink(id, targetDocId, linkType);
            setTargetDocId('');
            reloadDocumentData();
        } catch (err) {
            alert('Помилка створення зв’язку: ' + (err.response?.data?.message || err.message));
        }
    };

    if (loading) return <div className="page">Завантаження документа...</div>;
    if (error) return <div className="page error">Помилка: {error}</div>;
    if (!doc) return <div className="page">Документ не знайдено</div>;

    const canEdit = Boolean(isAdmin || (user?.userId && doc.authorId === user.userId));

    return (
        <div className="page">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: '12px' }}>
                <h1 style={{ margin: 0 }}>{doc.title || `Документ #${doc.documentId}`}</h1>
                {canEdit && (
                    <Link to={`/documents/${doc.documentId}/edit`} className="btn-link btn-sm">
                        Редагувати документ
                    </Link>
                )}
            </div>
            <p className="muted" style={{ fontSize: '14px' }}>
                ID: <strong>#{doc.documentId}</strong> | Категорія ID: <strong>{doc.categoryId ?? '—'}</strong> | Автор:{' '}
                <code>{doc.authorId ?? '—'}</code>
                {doc.createdAt && ` | Створено: ${formatUkDateTime(doc.createdAt)}`}
                {doc.updatedAt && ` | Оновлено: ${formatUkDateTime(doc.updatedAt)}`}
            </p>

            {/* Меню вкладок документа */}
            <div className="tabs">
                <button
                    type="button"
                    className={activeTab === 'content' ? 'active' : ''}
                    onClick={() => setActiveTab('content')}
                >
                    Документ
                </button>
                <button
                    type="button"
                    className={activeTab === 'changes' ? 'active' : ''}
                    onClick={() => setActiveTab('changes')}
                >
                    Зміни ({auditLogs.length})
                </button>
            </div>

            {activeTab === 'content' ? (
                <>
                    {/* Метадані JSONB з бейджами та кнопкою сирого JSON */}
                    {doc.properties && <JsonMetadataSection properties={doc.properties} />}

                    {/* Теги */}
                    <section className="card">
                        <h3>Теги</h3>
                        <div className="tags-list">
                            {docTags.length === 0 && <span className="muted">Тегів немає</span>}
                            {docTags.map((dt) => (
                                <span key={`${dt.documentId}-${dt.tagId}`} className="badge">
                                    #{tagMap[dt.tagId] || `Тег #${dt.tagId}`}
                                </span>
                            ))}
                        </div>
                        <form onSubmit={handleAssignTag} className="form-row" style={{ marginTop: '10px' }}>
                            <select value={selectedTagId} onChange={(e) => setSelectedTagId(e.target.value)}>
                                <option value="">Оберіть тег...</option>
                                {availableTags.map((t) => (
                                    <option key={t.tagId} value={t.tagId}>
                                        {t.name}
                                    </option>
                                ))}
                            </select>
                            <button type="submit" disabled={!selectedTagId}>
                                Призначити тег
                            </button>
                        </form>
                    </section>

                    {/* Контент-блоки з індивідуальною візуалізацією H1 / CODE / QUOTE / TEXT */}
                    <section className="card">
                        <h3>Вміст документа ({blocks.length})</h3>
                        {blocks.length === 0 ? (
                            <p className="muted">Блоки відсутні</p>
                        ) : (
                            blocks.map((block) => (
                                <BlockItemView key={block.blockId} block={block} />
                            ))
                        )}
                    </section>

                    {/* Вкладення */}
                    <section className="card">
                        <div className="card-header">
                            <h3>Вкладення ({attachments.length})</h3>
                            <label style={{ cursor: 'pointer' }}>
                                <input
                                    type="checkbox"
                                    checked={pdfsOnly}
                                    onChange={(e) => setPdfsOnly(e.target.checked)}
                                />{' '}
                                Тільки PDF
                            </label>
                        </div>
                        {attachments.length === 0 ? (
                            <p className="muted">Вкладень немає</p>
                        ) : (
                            <ul>
                                {attachments.map((att) => (
                                    <li key={att.attachmentId}>
                                        <strong>{att.fileName}</strong> — {att.mimeType || 'невідомий тип'} (
                                        {formatBytes(att.sizeBytes)})
                                    </li>
                                ))}
                            </ul>
                        )}
                    </section>

                    {/* Зв'язки між документами */}
                    <section className="card">
                        <h3>Зв’язки документа</h3>
                        <div className="grid-2">
                            <div>
                                <h4>Вихідні посилання ({outgoingLinks.length})</h4>
                                {outgoingLinks.length === 0 ? (
                                    <p className="muted">Немає</p>
                                ) : (
                                    <ul>
                                        {outgoingLinks.map((link) => (
                                            <li key={`${link.sourceDocId}-${link.targetDocId}`}>
                                                [{link.linkType}] →{' '}
                                                <Link to={`/documents/${link.targetDocId}`}>
                                                    Документ #{link.targetDocId}
                                                </Link>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>
                            <div>
                                <h4>Вхідні посилання ({incomingLinks.length})</h4>
                                {incomingLinks.length === 0 ? (
                                    <p className="muted">Немає</p>
                                ) : (
                                    <ul>
                                        {incomingLinks.map((link) => (
                                            <li key={`${link.sourceDocId}-${link.targetDocId}`}>
                                                <Link to={`/documents/${link.sourceDocId}`}>
                                                    Документ #{link.sourceDocId}
                                                </Link>{' '}
                                                → [{link.linkType}]
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>
                        </div>

                        <form onSubmit={handleCreateLink} className="form-row" style={{ marginTop: '12px' }}>
                            <input
                                type="number"
                                value={targetDocId}
                                onChange={(e) => setTargetDocId(e.target.value)}
                                placeholder="ID цільового документа"
                            />
                            <input
                                type="text"
                                value={linkType}
                                onChange={(e) => setLinkType(e.target.value)}
                                placeholder="Тип (напр. REFERENCES)"
                                maxLength={20}
                            />
                            <button type="submit">Створити зв’язок</button>
                        </form>
                    </section>
                </>
            ) : (
                <section className="card">
                    <div className="card-header" style={{ flexWrap: 'wrap', gap: '10px' }}>
                        <h3 style={{ margin: 0 }}>
                            Журнал змін документа #{doc.documentId} ({filteredLogs.length})
                        </h3>

                        <div className="form-row">
                            {distinctActions.length > 1 && (
                                <select
                                    value={actionFilter}
                                    onChange={(e) => setActionFilter(e.target.value)}
                                    style={{ flex: 'none', width: '170px' }}
                                >
                                    <option value="ALL">Усі дії ({auditLogs.length})</option>
                                    {distinctActions.map((act) => (
                                        <option key={act} value={act}>
                                            {act}
                                        </option>
                                    ))}
                                </select>
                            )}
                            <button
                                type="button"
                                onClick={reloadAuditLogsOnly}
                                disabled={loadingLogs}
                            >
                                {loadingLogs ? 'Оновлення...' : 'Оновити журнал'}
                            </button>
                        </div>
                    </div>

                    {logsError && <div className="error">Помилка завантаження журналу змін: {logsError}</div>}

                    {filteredLogs.length === 0 ? (
                        <p className="muted" style={{ margin: 0 }}>
                            Для цього документа записів у журналі змін не знайдено.
                        </p>
                    ) : (
                        <table>
                            <thead>
                            <tr>
                                <th>Log ID</th>
                                <th>Дата і час</th>
                                <th>Дія</th>
                                <th>Користувач</th>
                            </tr>
                            </thead>
                            <tbody>
                            {filteredLogs.map((log) => (
                                <tr key={log.logId}>
                                    <td>#{log.logId}</td>
                                    <td>{formatUkDateTime(log.createdAt)}</td>
                                    <td>
                                        <span className={getActionBadgeClass(log.action)}>
                                            {log.action}
                                        </span>
                                    </td>
                                    <td>
                                        {log.username ? (
                                            <>
                                                <strong>{log.username}</strong>
                                                {log.userEmail && (
                                                    <span className="muted" style={{ fontSize: '12px', marginLeft: '6px' }}>
                                                        ({log.userEmail})
                                                    </span>
                                                )}
                                            </>
                                        ) : log.userId ? (
                                            <code>{log.userId}</code>
                                        ) : (
                                            <span className="muted">Система / невідомо</span>
                                        )}
                                    </td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    )}
                </section>
            )}
        </div>
    );
};

export default DocumentPage;
