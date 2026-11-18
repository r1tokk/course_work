import React, { useState, useEffect, useCallback, useMemo } from 'react';
import { useParams, Link } from 'react-router-dom';
import {
    DocumentService,
    TagService,
    AttachmentService,
    DocumentLinkService,
} from '../api/apiServices';

const DocumentPage = () => {
    const { id } = useParams();
    const [doc, setDoc] = useState(null);
    const [blocks, setBlocks] = useState([]);
    const [docTags, setDocTags] = useState([]);
    const [allTags, setAllTags] = useState([]);
    const [attachments, setAttachments] = useState([]);
    const [pdfsOnly, setPdfsOnly] = useState(false);
    const [incomingLinks, setIncomingLinks] = useState([]);
    const [outgoingLinks, setOutgoingLinks] = useState([]);

    const [selectedTagId, setSelectedTagId] = useState('');
    const [targetDocId, setTargetDocId] = useState('');
    const [linkType, setLinkType] = useState('RELATED');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    const loadDocumentData = useCallback(async () => {
        try {
            setLoading(true);
            setError(null);
            const [docRes, blocksRes, docTagsRes, allTagsRes, attRes, inRes, outRes] =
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
                ]);

            setDoc(docRes.data);
            setBlocks(blocksRes.data);
            setDocTags(docTagsRes.data);
            setAllTags(allTagsRes.data);
            setAttachments(attRes.data);
            setIncomingLinks(inRes.data);
            setOutgoingLinks(outRes.data);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoading(false);
        }
    }, [id, pdfsOnly]);

    useEffect(() => {
        if (id) loadDocumentData();
    }, [id, loadDocumentData]);

    // Словник tagId -> name для швидкого відображення назв тегів документа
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

    const handleAssignTag = async (e) => {
        e.preventDefault();
        if (!selectedTagId) return;
        try {
            await TagService.assignTag(id, selectedTagId);
            setSelectedTagId('');
            loadDocumentData();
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
            loadDocumentData();
        } catch (err) {
            alert('Помилка створення зв’язку: ' + (err.response?.data?.message || err.message));
        }
    };

    const formatBytes = (bytes) => {
        if (bytes == null) return '—';
        if (bytes < 1024) return `${bytes} B`;
        if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
        return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
    };

    const formatProperties = (props) => {
        if (!props) return null;
        try {
            const obj = typeof props === 'string' ? JSON.parse(props) : props;
            return JSON.stringify(obj, null, 2);
        } catch {
            return props;
        }
    };

    if (loading) return <div className="page">Завантаження документа...</div>;
    if (error) return <div className="page error">Помилка: {error}</div>;
    if (!doc) return <div className="page">Документ не знайдено</div>;

    return (
        <div className="page">
            <h1>{doc.title || `Документ #${doc.documentId}`}</h1>
            <p className="muted" style={{ fontSize: '14px' }}>
                ID: {doc.documentId} | Категорія ID: {doc.categoryId ?? '—'} | Автор: {doc.authorId ?? '—'}
                {doc.createdAt && ` | Створено: ${doc.createdAt}`}
                {doc.updatedAt && ` | Оновлено: ${doc.updatedAt}`}
            </p>

            {/* Властивості (JSONB) */}
            {doc.properties && (
                <section className="card">
                    <h3>Властивості (JSONB)</h3>
                    <pre>{formatProperties(doc.properties)}</pre>
                </section>
            )}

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

            {/* Контент-блоки */}
            <section className="card">
                <h3>Вміст документа</h3>
                {blocks.length === 0 ? (
                    <p className="muted">Блоки відсутні</p>
                ) : (
                    blocks.map((block) => (
                        <div key={block.blockId} className="block-item">
                            <div className="muted" style={{ fontSize: '12px', marginBottom: '4px' }}>
                                #{block.sortOrder} • {block.blockType}
                            </div>
                            <div>{block.content}</div>
                        </div>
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
                <h3>Зв'язки документа</h3>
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
                    <button type="submit">Створити зв'язок</button>
                </form>
            </section>
        </div>
    );
};

export default DocumentPage;