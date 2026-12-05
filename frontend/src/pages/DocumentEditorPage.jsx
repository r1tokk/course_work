import { useState, useEffect } from 'react';
import { useNavigate, useParams, Link } from 'react-router-dom';
import { DocumentService, CategoryService, TagService } from '../api/apiServices';
import { BlockItemView, JsonMetadataSection } from '../components/DocumentContentView';
import { parseJsonProperties } from '../utils/documentFormatters';

let nextLocalBlockKey = 1;
const createDraftBlock = (blockType = 'TEXT', content = '') => ({
    localKey: `draft-${nextLocalBlockKey++}`,
    blockType,
    content,
});

const BLOCK_TYPE_LABELS = {
    H1: 'Заголовок (H1)',
    TEXT: 'Текст (TEXT)',
    CODE: 'Код (CODE)',
    QUOTE: 'Цитата (QUOTE)',
};

const DocumentEditorPage = () => {
    const { id } = useParams();
    const isEditMode = Boolean(id);
    const navigate = useNavigate();

    const [viewMode, setViewMode] = useState('edit'); // 'edit' | 'preview'

    const [title, setTitle] = useState('');
    const [categoryId, setCategoryId] = useState('');

    // Метадані JSONB
    const [metaStatus, setMetaStatus] = useState('published');
    const [metaPriority, setMetaPriority] = useState('1');
    const [metaVersion, setMetaVersion] = useState('1');
    const [useCustomJson, setUseCustomJson] = useState(false);
    const [customJson, setCustomJson] = useState('{"status": "published", "priority": 1, "version": 1}');

    const [selectedTagIds, setSelectedTagIds] = useState([]);
    const [blocks, setBlocks] = useState(() => [
        createDraftBlock('H1', ''),
        createDraftBlock('TEXT', ''),
    ]);

    const [categories, setCategories] = useState([]);
    const [allTags, setAllTags] = useState([]);
    const [loadingInit, setLoadingInit] = useState(true);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState(null);

    useEffect(() => {
        let active = true;
        const init = async () => {
            try {
                const promises = [CategoryService.getAll(), TagService.getAllTags()];
                if (isEditMode) {
                    promises.push(DocumentService.getDocument(id));
                    promises.push(DocumentService.getDocumentBlocks(id));
                }

                const [catRes, tagsRes, docRes, blocksRes] = await Promise.all(promises);
                if (!active) return;

                setCategories(catRes.data || []);
                setAllTags(tagsRes.data || []);

                if (isEditMode && docRes?.data) {
                    const doc = docRes.data;
                    setTitle(doc.title || '');
                    setCategoryId(doc.categoryId != null ? String(doc.categoryId) : '');

                    const parsedProps = parseJsonProperties(doc.properties);
                    if (parsedProps && typeof parsedProps === 'object') {
                        setMetaStatus(parsedProps.status ? String(parsedProps.status) : 'published');
                        setMetaPriority(parsedProps.priority != null ? String(parsedProps.priority) : '');
                        setMetaVersion(parsedProps.version != null ? String(parsedProps.version) : '1');
                        setCustomJson(JSON.stringify(parsedProps, null, 2));
                    } else if (doc.properties) {
                        setUseCustomJson(true);
                        setCustomJson(String(doc.properties));
                    }

                    const loadedBlocks = blocksRes?.data || [];
                    if (loadedBlocks.length > 0) {
                        setBlocks(
                            loadedBlocks.map((b) =>
                                createDraftBlock(b.blockType || 'TEXT', b.content || '')
                            )
                        );
                    } else {
                        setBlocks([createDraftBlock('TEXT', '')]);
                    }
                }
            } catch (err) {
                if (active) {
                    setError(err.response?.data?.message || err.message);
                }
            } finally {
                if (active) {
                    setLoadingInit(false);
                }
            }
        };

        init();
        return () => {
            active = false;
        };
    }, [id, isEditMode]);

    const buildPropertiesJsonString = () => {
        if (useCustomJson) {
            return customJson.trim();
        }
        const obj = {};
        if (metaStatus) obj.status = metaStatus;
        if (metaPriority) {
            obj.priority = /^\d+$/.test(metaPriority) ? Number(metaPriority) : metaPriority;
        }
        if (metaVersion) {
            obj.version = /^\d+$/.test(metaVersion) ? Number(metaVersion) : metaVersion;
        }
        return JSON.stringify(obj);
    };

    const handleAddBlock = (type) => {
        setBlocks((prev) => [...prev, createDraftBlock(type, '')]);
    };

    const handleBlockChange = (index, field, value) => {
        setBlocks((prev) => {
            const copy = [...prev];
            copy[index] = { ...copy[index], [field]: value };
            return copy;
        });
    };

    const handleMoveBlock = (index, direction) => {
        const targetIndex = index + direction;
        if (targetIndex < 0 || targetIndex >= blocks.length) return;
        setBlocks((prev) => {
            const copy = [...prev];
            const temp = copy[index];
            copy[index] = copy[targetIndex];
            copy[targetIndex] = temp;
            return copy;
        });
    };

    const handleRemoveBlock = (index) => {
        setBlocks((prev) => (prev.length <= 1 ? [createDraftBlock('TEXT', '')] : prev.filter((_, i) => i !== index)));
    };

    const toggleTagSelection = (tagId) => {
        setSelectedTagIds((prev) =>
            prev.includes(tagId) ? prev.filter((t) => t !== tagId) : [...prev, tagId]
        );
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError(null);

        if (!title.trim()) {
            setError('Введіть назву документа');
            return;
        }

        const propsJson = buildPropertiesJsonString();
        try {
            const parsed = JSON.parse(propsJson);
            if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
                setError('Метадані JSONB повинні бути валідним JSON-об’єктом');
                return;
            }
        } catch {
            setError('Помилка синтаксису у JSONB-метаданих');
            return;
        }

        const preparedBlocks = blocks
            .filter((b) => b.content && b.content.trim().length > 0)
            .map((b, idx) => ({
                blockType: b.blockType,
                content: b.content,
                sortOrder: idx + 1,
            }));

        if (preparedBlocks.length === 0) {
            setError('Додайте хоча б один непорожній блок вмісту документа');
            return;
        }

        const payload = {
            title: title.trim(),
            categoryId: categoryId ? Number(categoryId) : null,
            properties: propsJson,
            blocks: preparedBlocks,
            ...(!isEditMode && selectedTagIds.length > 0 ? { tagIds: selectedTagIds } : {}),
        };

        try {
            setSaving(true);
            const res = isEditMode
                ? await DocumentService.updateDocument(id, payload)
                : await DocumentService.createDocument(payload);
            navigate(`/documents/${res.data.documentId}`);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setSaving(false);
        }
    };

    if (loadingInit) {
        return <div className="page">Завантаження редактора...</div>;
    }

    const previewProperties = (() => {
        try {
            return buildPropertiesJsonString();
        } catch {
            return null;
        }
    })();

    return (
        <div className="page">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: '12px', marginBottom: '16px' }}>
                <h1 style={{ margin: 0 }}>
                    {isEditMode ? `Редагування документа #${id}` : 'Створення нового документа'}
                </h1>

                <Link
                    to={isEditMode ? `/documents/${id}` : '/my-documents'}
                    className="btn-secondary btn-link"
                    style={{ background: '#e5e7eb', color: '#1f2937' }}
                >
                    Скасувати
                </Link>
            </div>

            <div className="tabs">
                <button
                    type="button"
                    className={viewMode === 'edit' ? 'active' : ''}
                    onClick={() => setViewMode('edit')}
                >
                    Редактор
                </button>
                <button
                    type="button"
                    className={viewMode === 'preview' ? 'active' : ''}
                    onClick={() => setViewMode('preview')}
                >
                    Попередній перегляд
                </button>
            </div>

            {error && <div className="error">{error}</div>}

            {viewMode === 'preview' ? (
                <div>
                    <section className="card">
                        <h2 style={{ marginTop: 0 }}>{title.trim() || 'Без назви'}</h2>
                        <p className="muted" style={{ fontSize: '13px', marginBottom: 0 }}>
                            Категорія ID: <strong>{categoryId || '—'}</strong> | Блоків:{' '}
                            <strong>{blocks.filter((b) => b.content.trim()).length}</strong>
                        </p>
                    </section>

                    {previewProperties && <JsonMetadataSection properties={previewProperties} />}

                    <section className="card">
                        <h3>Вміст документа</h3>
                        {blocks.filter((b) => b.content.trim()).length === 0 ? (
                            <p className="muted">Додайте текст у блоки для перегляду</p>
                        ) : (
                            blocks
                                .filter((b) => b.content.trim())
                                .map((b, idx) => (
                                    <BlockItemView
                                        key={b.localKey}
                                        block={{
                                            blockType: b.blockType,
                                            content: b.content,
                                            sortOrder: idx + 1,
                                        }}
                                    />
                                ))
                        )}
                    </section>
                </div>
            ) : (
                <form onSubmit={handleSubmit}>
                    {/* Основні реквізити */}
                    <section className="card">
                        <h3 style={{ marginTop: 0 }}>Основна інформація</h3>
                        <div style={{ marginBottom: '12px' }}>
                            <label style={{ display: 'block', marginBottom: '4px', fontWeight: 500 }}>
                                Заголовок документа *
                            </label>
                            <input
                                type="text"
                                value={title}
                                onChange={(e) => setTitle(e.target.value)}
                                placeholder="Наприклад: Оптимізація GIN-індексів у PostgreSQL"
                                maxLength={255}
                                style={{ width: '100%' }}
                                required
                            />
                        </div>

                        <div>
                            <label style={{ display: 'block', marginBottom: '4px', fontWeight: 500 }}>
                                Категорія
                            </label>
                            <select
                                value={categoryId}
                                onChange={(e) => setCategoryId(e.target.value)}
                                style={{ width: '100%' }}
                            >
                                <option value="">— Без категорії —</option>
                                {categories.map((cat) => (
                                    <option key={cat.categoryId} value={cat.categoryId}>
                                        {cat.path ? `${cat.path} — ${cat.name}` : cat.name} (#{cat.categoryId})
                                    </option>
                                ))}
                            </select>
                        </div>
                    </section>

                    {/* Метадані JSONB */}
                    <section className="card">
                        <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                            <h3 style={{ margin: 0 }}>Метадані (JSONB)</h3>
                            <button
                                type="button"
                                className="btn-secondary btn-sm"
                                onClick={() => {
                                    if (!useCustomJson) {
                                        setCustomJson(JSON.stringify(JSON.parse(buildPropertiesJsonString()), null, 2));
                                    }
                                    setUseCustomJson((prev) => !prev);
                                }}
                            >
                                {useCustomJson ? 'Простий конструктор' : 'Редагувати сирий JSON'}
                            </button>
                        </div>

                        {useCustomJson ? (
                            <textarea
                                value={customJson}
                                onChange={(e) => setCustomJson(e.target.value)}
                                rows={4}
                                style={{
                                    width: '100%',
                                    padding: '10px',
                                    borderRadius: '6px',
                                    border: '1px solid #d1d5db',
                                    fontFamily: 'ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace',
                                    fontSize: '13px',
                                }}
                            />
                        ) : (
                            <div className="form-row">
                                <label style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                    Статус:
                                    <select
                                        value={metaStatus}
                                        onChange={(e) => setMetaStatus(e.target.value)}
                                        style={{ flex: 'none', width: '160px' }}
                                    >
                                        <option value="published">published</option>
                                        <option value="draft">draft</option>
                                        <option value="review">review</option>
                                        <option value="archived">archived</option>
                                    </select>
                                </label>

                                <label style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                    Пріоритет:
                                    <select
                                        value={metaPriority}
                                        onChange={(e) => setMetaPriority(e.target.value)}
                                        style={{ flex: 'none', width: '140px' }}
                                    >
                                        <option value="">Не вказано</option>
                                        <option value="1">1</option>
                                        <option value="2">2</option>
                                        <option value="3">3</option>
                                        <option value="4">4</option>
                                        <option value="5">5</option>
                                    </select>
                                </label>

                                <label style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                    Версія:
                                    <input
                                        type="number"
                                        min="1"
                                        value={metaVersion}
                                        onChange={(e) => setMetaVersion(e.target.value)}
                                        style={{ flex: 'none', width: '90px' }}
                                    />
                                </label>
                            </div>
                        )}
                    </section>

                    {/* Теги (при створенні нового документа) */}
                    {!isEditMode && allTags.length > 0 && (
                        <section className="card">
                            <h3 style={{ marginTop: 0 }}>Теги документа</h3>
                            <div className="preset-chips" style={{ marginTop: 0 }}>
                                {allTags.map((tag) => {
                                    const active = selectedTagIds.includes(tag.tagId);
                                    return (
                                        <button
                                            key={tag.tagId}
                                            type="button"
                                            className={`chip-btn ${active ? 'active' : ''}`}
                                            onClick={() => toggleTagSelection(tag.tagId)}
                                        >
                                            #{tag.name}
                                        </button>
                                    );
                                })}
                            </div>
                        </section>
                    )}

                    {/* Конструктор блоків */}
                    <section className="card">
                        <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                            <h3 style={{ margin: 0 }}>Блоки вмісту ({blocks.length})</h3>
                            <div className="form-row" style={{ gap: '6px' }}>
                                <button
                                    type="button"
                                    className="btn-secondary btn-sm"
                                    onClick={() => handleAddBlock('H1')}
                                >
                                    + H1
                                </button>
                                <button
                                    type="button"
                                    className="btn-secondary btn-sm"
                                    onClick={() => handleAddBlock('TEXT')}
                                >
                                    + TEXT
                                </button>
                                <button
                                    type="button"
                                    className="btn-secondary btn-sm"
                                    onClick={() => handleAddBlock('CODE')}
                                >
                                    + CODE
                                </button>
                                <button
                                    type="button"
                                    className="btn-secondary btn-sm"
                                    onClick={() => handleAddBlock('QUOTE')}
                                >
                                    + QUOTE
                                </button>
                            </div>
                        </div>

                        {blocks.map((block, index) => (
                            <div
                                key={block.localKey}
                                style={{
                                    border: '1px solid #e5e7eb',
                                    borderRadius: '8px',
                                    padding: '12px',
                                    marginBottom: '12px',
                                    background: '#f9fafb',
                                }}
                            >
                                <div className="card-header" style={{ marginBottom: '8px', flexWrap: 'wrap', gap: '8px' }}>
                                    <div className="form-row" style={{ gap: '8px' }}>
                                        <span className="badge">Блок #{index + 1}</span>
                                        <select
                                            value={block.blockType}
                                            onChange={(e) => handleBlockChange(index, 'blockType', e.target.value)}
                                            style={{ flex: 'none', width: '185px', padding: '5px 10px' }}
                                        >
                                            {Object.entries(BLOCK_TYPE_LABELS).map(([type, label]) => (
                                                <option key={type} value={type}>
                                                    {label}
                                                </option>
                                            ))}
                                        </select>
                                    </div>

                                    <div className="form-row" style={{ gap: '6px' }}>
                                        <button
                                            type="button"
                                            className="btn-secondary btn-sm"
                                            onClick={() => handleMoveBlock(index, -1)}
                                            disabled={index === 0}
                                            title="Перемістити вгору"
                                        >
                                            ↑
                                        </button>
                                        <button
                                            type="button"
                                            className="btn-secondary btn-sm"
                                            onClick={() => handleMoveBlock(index, 1)}
                                            disabled={index === blocks.length - 1}
                                            title="Перемістити вниз"
                                        >
                                            ↓
                                        </button>
                                        <button
                                            type="button"
                                            className="btn-secondary btn-sm"
                                            onClick={() => handleRemoveBlock(index)}
                                            title="Видалити блок"
                                        >
                                            ✕
                                        </button>
                                    </div>
                                </div>

                                <textarea
                                    value={block.content}
                                    onChange={(e) => handleBlockChange(index, 'content', e.target.value)}
                                    rows={block.blockType === 'H1' ? 2 : 4}
                                    placeholder={
                                        block.blockType === 'H1'
                                            ? 'Введіть заголовок розділу...'
                                            : block.blockType === 'CODE'
                                              ? 'Вставте фрагмент SQL або коду...'
                                              : block.blockType === 'QUOTE'
                                                ? 'Введіть текст цитати або примітки...'
                                                : 'Введіть текст абзацу...'
                                    }
                                    style={{
                                        width: '100%',
                                        padding: '10px',
                                        borderRadius: '6px',
                                        border: '1px solid #d1d5db',
                                        fontSize: '14px',
                                        fontFamily:
                                            block.blockType === 'CODE'
                                                ? 'ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace'
                                                : 'inherit',
                                        background: block.blockType === 'CODE' ? '#0f172a' : '#ffffff',
                                        color: block.blockType === 'CODE' ? '#e2e8f0' : '#1f2937',
                                    }}
                                />
                            </div>
                        ))}
                    </section>

                    <div className="form-row" style={{ justifyContent: 'flex-end' }}>
                        <button type="submit" disabled={saving}>
                            {saving
                                ? 'Збереження...'
                                : isEditMode
                                  ? 'Зберегти зміни документа'
                                  : 'Опублікувати документ'}
                        </button>
                    </div>
                </form>
            )}
        </div>
    );
};

export default DocumentEditorPage;
