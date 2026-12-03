import { useState } from 'react';
import { parseJsonProperties } from '../utils/documentFormatters';

const formatBadgeValue = (val) => {
    if (val === null || val === undefined) return 'null';
    if (typeof val === 'boolean') return val ? 'так' : 'ні';
    if (Array.isArray(val)) return val.join(', ');
    if (typeof val === 'object') return JSON.stringify(val);
    return String(val);
};

const getMetaBadgeStyle = (key, val) => {
    if (key === 'status') {
        const lower = String(val).toLowerCase();
        if (lower === 'published' || lower === 'active') {
            return { background: '#dcfce7', borderColor: '#bbf7d0', color: '#166534' };
        }
        if (lower === 'draft' || lower === 'archived') {
            return { background: '#fef3c7', borderColor: '#fde68a', color: '#92400e' };
        }
    }
    return undefined;
};

export const JsonMetadataSection = ({ properties, compact = false }) => {
    const [showRaw, setShowRaw] = useState(false);

    if (!properties) return null;

    const parsed = parseJsonProperties(properties);
    const entries = parsed && typeof parsed === 'object' && !Array.isArray(parsed)
        ? Object.entries(parsed)
        : null;
    const rawFormatted = parsed ? JSON.stringify(parsed, null, 2) : String(properties);

    if (compact) {
        return (
            <div style={{ marginTop: '8px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                    {entries && entries.length > 0 ? (
                        <div className="meta-badges-list">
                            {entries.map(([key, val]) => (
                                <span key={key} className="meta-badge" style={getMetaBadgeStyle(key, val)}>
                                    <span className="meta-badge-key">{key}:</span>
                                    <strong>{formatBadgeValue(val)}</strong>
                                </span>
                            ))}
                        </div>
                    ) : (
                        <code style={{ fontSize: '12px' }}>{rawFormatted}</code>
                    )}

                    <button
                        type="button"
                        className="btn-secondary btn-sm"
                        onClick={() => setShowRaw((prev) => !prev)}
                    >
                        {showRaw ? 'Сховати сирий JSON' : 'Показати сирий JSON'}
                    </button>
                </div>

                {showRaw && (
                    <pre style={{ marginTop: '8px', marginBottom: 0, fontSize: '12px' }}>
                        {rawFormatted}
                    </pre>
                )}
            </div>
        );
    }

    return (
        <section className="card">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                <h3 style={{ margin: 0 }}>Метадані (JSONB)</h3>
                <button
                    type="button"
                    className="btn-secondary btn-sm"
                    onClick={() => setShowRaw((prev) => !prev)}
                >
                    {showRaw ? 'Сховати сирий JSON' : 'Показати сирий JSON'}
                </button>
            </div>

            {entries && entries.length > 0 ? (
                <div className="meta-badges-list">
                    {entries.map(([key, val]) => (
                        <span key={key} className="meta-badge" style={getMetaBadgeStyle(key, val)}>
                            <span className="meta-badge-key">{key}:</span>
                            <strong>{formatBadgeValue(val)}</strong>
                        </span>
                    ))}
                </div>
            ) : (
                <p className="muted" style={{ margin: 0 }}>Не вдалося розібрати ключі JSON</p>
            )}

            {showRaw && (
                <pre style={{ marginTop: '10px', marginBottom: 0, fontSize: '12px' }}>
                    {rawFormatted}
                </pre>
            )}
        </section>
    );
};

export const BlockItemView = ({ block }) => {
    const rawType = (block?.blockType || 'TEXT').toUpperCase();
    const orderLabel = block?.sortOrder != null ? `#${block.sortOrder} • ${rawType}` : rawType;

    if (rawType === 'H1' || rawType === 'HEADING') {
        return (
            <div className="doc-block-h1">
                <div className="doc-block-meta">{orderLabel}</div>
                <h2>{block.content}</h2>
            </div>
        );
    }

    if (rawType === 'H2' || rawType === 'H3') {
        return (
            <div className="doc-block-h1">
                <div className="doc-block-meta">{orderLabel}</div>
                <h3 style={{ margin: '2px 0 0 0' }}>{block.content}</h3>
            </div>
        );
    }

    if (rawType === 'CODE') {
        return (
            <div className="doc-block-code">
                <div className="doc-block-code-header">
                    <span>{orderLabel}</span>
                </div>
                <pre><code>{block.content}</code></pre>
            </div>
        );
    }

    if (rawType === 'QUOTE') {
        return (
            <div className="doc-block-quote">
                <div className="doc-block-meta" style={{ color: '#4f46e5' }}>{orderLabel}</div>
                <blockquote>«{block.content}»</blockquote>
            </div>
        );
    }

    return (
        <div className="doc-block-text">
            <div className="doc-block-meta">{orderLabel}</div>
            <div>{block.content}</div>
        </div>
    );
};
