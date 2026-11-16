import React, { useState, useEffect, useCallback } from 'react';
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

    const handleAssignTag = async (e) => {
        e.preventDefault();
        if (!selectedTagId) return;
        try {
            await TagService.assignTag(id, selectedTagId);
            setSelectedTagId('');
            loadDocumentData();
        } catch (err) {
            alert('Помилка додавання тегу: ' + err.message);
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
            alert('Помилка створення зв’язку: ' + err.message);
        }
    };

    if (loading) return <div className="page">Завантаження документа...</div>;
    if (error) return <div className="page error">Помилка: {error}</div>;
    if (!doc) return <div className="page">Документ не знайдено</div>;

    return (
        <div className="page">
            <h1>{doc.title || `Документ #${id}`}</h1>

            {/* Теги */}
            <section className="card">
                <h3>Теги</h3>
                <div className="tags-list">
                    {docTags.length === 0 && <span className="muted">Тегів немає</span>}
                    {docTags.map((item) => {
                        const tag = item.tag || item;
                        return (
                            <span key={item.id || tag.id} className="badge">
                                #{tag.name || tag.id}
                            </span>
                        );
                    })}
                </div>
                <form onSubmit={handleAssignTag} className="form-row" style={{ marginTop: '10px' }}>
                    <select value={selectedTagId} onChange={(e) => setSelectedTagId(e.target.value)}>
                        <option value="">Оберіть тег...</option>
                        {allTags.map((t) => (
                            <option key={t.id} value={t.id}>
                                {t.name}
                            </option>
                        ))}
                    </select>
                    <button type="submit">Призначити тег</button>
                </form>
            </section>

            {/* Контент-блоки */}
            <section className="card">
                <h3>Вміст документа</h3>
                {blocks.length === 0 ? (
                    <p className="muted">Блоки відсутні</p>
                ) : (
                    blocks.map((block) => (
                        <div key={block.id} className="block-item">
                            {block.content}
                        </div>
                    ))
                )}
            </section>

            {/* Вкладення */}
            <section className="card">
                <div className="card-header">
                    <h3>Вкладення ({attachments.length})</h3>
                    <label>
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
                            <li key={att.id}>
                                {att.fileName || att.filename || `Файл #${att.id}`} ({att.fileType || att.mimeType})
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
                        <ul>
                            {outgoingLinks.map((link) => {
                                const target = link.targetDocId || link.targetDocument?.id || link.targetId;
                                return (
                                    <li key={link.id}>
                                        [{link.linkType || link.type}] →{' '}
                                        <Link to={`/documents/${target}`}>Документ #{target}</Link>
                                    </li>
                                );
                            })}
                        </ul>
                    </div>
                    <div>
                        <h4>Вхідні посилання ({incomingLinks.length})</h4>
                        <ul>
                            {incomingLinks.map((link) => {
                                const source = link.sourceDocId || link.sourceDocument?.id || link.sourceId;
                                return (
                                    <li key={link.id}>
                                        <Link to={`/documents/${source}`}>Документ #{source}</Link> → [
                                        {link.linkType || link.type}]
                                    </li>
                                );
                            })}
                        </ul>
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
                    />
                    <button type="submit">Створити зв'язок</button>
                </form>
            </section>
        </div>
    );
};

export default DocumentPage;