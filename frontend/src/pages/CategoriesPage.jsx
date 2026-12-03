import { useState, useEffect, useCallback } from 'react';
import { CategoryService } from '../api/apiServices';

const extractCleanBranchPath = (rawLquery) => {
    if (!rawLquery) return '';
    const cleaned = rawLquery
        .trim()
        .replace(/\.\*.*$/, '')
        .replace(/^\*.*$/, '');
    return cleaned;
};

const CategoriesPage = () => {
    const [parentId, setParentId] = useState('1');
    const [lquery, setLquery] = useState('*{1}');
    const [activePath, setActivePath] = useState('');
    const [viewTitle, setViewTitle] = useState('Кореневі категорії (*{1})');

    const [categories, setCategories] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    const loadSubTreeByQuery = useCallback(async (targetLquery, branchPath = '', label = null) => {
        try {
            setLoading(true);
            setError(null);
            setLquery(targetLquery);
            setActivePath(branchPath);
            setViewTitle(label || `Піддерево: ${targetLquery}`);
            const res = await CategoryService.getSubTree(targetLquery);
            setCategories(res.data || []);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoading(false);
        }
    }, []);

    const loadChildrenByCategory = useCallback(async (catId, catPath = '', catName = '') => {
        try {
            setLoading(true);
            setError(null);
            setParentId(String(catId));
            if (catPath) setActivePath(catPath);
            setViewTitle(
                catName
                    ? `Прямі підкатегорії «${catName}» (ID #${catId})`
                    : `Прямі підкатегорії (Parent ID #${catId})`
            );
            const res = await CategoryService.getChildren(catId);
            setCategories(res.data || []);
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
                const res = await CategoryService.getSubTree('*{1}');
                if (active) {
                    setCategories(res.data || []);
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

    const handleFormChildren = (e) => {
        e.preventDefault();
        if (!parentId) return;
        loadChildrenByCategory(parentId, activePath);
    };

    const handleFormTree = (e) => {
        e.preventDefault();
        if (!lquery.trim()) return;
        const trimmed = lquery.trim();
        loadSubTreeByQuery(trimmed, extractCleanBranchPath(trimmed));
    };

    const handleNavigateSegment = (segmentPrefix) => {
        loadSubTreeByQuery(`${segmentPrefix}.*`, segmentPrefix, `Гілка: ${segmentPrefix}.*`);
    };

    const handleLoadRoot = () => {
        loadSubTreeByQuery('*{1}', '', 'Кореневі категорії (*{1})');
    };

    const activeSegments = activePath ? activePath.split('.').filter(Boolean) : [];

    const renderPathBreadcrumbs = (pathStr) => {
        if (!pathStr) return '—';
        const parts = String(pathStr).split('.').filter(Boolean);
        return (
            <div className="breadcrumbs" onClick={(e) => e.stopPropagation()}>
                {parts.map((part, index) => {
                    const prefix = parts.slice(0, index + 1).join('.');
                    return (
                        <span key={prefix} style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                            {index > 0 && <span className="breadcrumb-sep">.</span>}
                            <button
                                type="button"
                                className="breadcrumb-seg"
                                title={`Перейти до піддерева ${prefix}.*`}
                                onClick={() => handleNavigateSegment(prefix)}
                            >
                                {part}
                            </button>
                        </span>
                    );
                })}
            </div>
        );
    };

    return (
        <div className="page">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: '12px', marginBottom: '16px' }}>
                <h1 style={{ margin: 0 }}>Категорії та дерево (ltree)</h1>
                <button type="button" className="btn-secondary" onClick={handleLoadRoot} disabled={loading}>
                    Кореневі категорії (*&#123;1&#125;)
                </button>
            </div>

            <div className="grid-2">
                <form onSubmit={handleFormChildren} className="card">
                    <h3>Прямі підкатегорії (за ID)</h3>
                    <div className="form-row">
                        <input
                            type="number"
                            value={parentId}
                            onChange={(e) => setParentId(e.target.value)}
                            placeholder="ID батьківської категорії"
                        />
                        <button type="submit" disabled={loading}>
                            Отримати дітей
                        </button>
                    </div>
                </form>

                <form onSubmit={handleFormTree} className="card">
                    <h3>Пошук піддерева (lquery)</h3>
                    <div className="form-row">
                        <input
                            type="text"
                            value={lquery}
                            onChange={(e) => setLquery(e.target.value)}
                            placeholder="IT.Databases.*"
                        />
                        <button type="submit" disabled={loading}>
                            Знайти дерево
                        </button>
                    </div>
                </form>
            </div>

            {error && <div className="error">Помилка: {error}</div>}

            <div className="card">
                <div className="card-header" style={{ flexWrap: 'wrap', gap: '10px' }}>
                    <div>
                        <h3 style={{ margin: 0 }}>
                            {viewTitle} ({categories.length})
                        </h3>
                        <div className="breadcrumbs" style={{ marginTop: '8px' }}>
                            <button
                                type="button"
                                className="breadcrumb-seg"
                                onClick={handleLoadRoot}
                            >
                                Корінь
                            </button>
                            {activeSegments.map((seg, idx) => {
                                const prefix = activeSegments.slice(0, idx + 1).join('.');
                                return (
                                    <span key={prefix} style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                                        <span className="breadcrumb-sep">/</span>
                                        <button
                                            type="button"
                                            className="breadcrumb-seg"
                                            onClick={() => handleNavigateSegment(prefix)}
                                        >
                                            {seg}
                                        </button>
                                    </span>
                                );
                            })}
                        </div>
                    </div>

                    <span className="muted" style={{ fontSize: '12px' }}>
                        Натисніть на рядок, сегмент шляху або кнопки «Діти» / «Піддерево» для навігації
                    </span>
                </div>

                {loading ? (
                    <p className="muted">Завантаження категорій...</p>
                ) : categories.length === 0 ? (
                    <p className="muted">У цій гілці підкатегорій не знайдено</p>
                ) : (
                    <table>
                        <thead>
                        <tr>
                            <th>ID</th>
                            <th>Parent ID</th>
                            <th>Назва</th>
                            <th>Шлях (ltree breadcrumbs)</th>
                            <th>Навігація</th>
                        </tr>
                        </thead>
                        <tbody>
                        {categories.map((cat) => (
                            <tr
                                key={cat.categoryId}
                                className="user-row-clickable"
                                title={`Відкрити піддерево ${cat.path}.*`}
                                onClick={() =>
                                    cat.path
                                        ? handleNavigateSegment(cat.path)
                                        : loadChildrenByCategory(cat.categoryId, '', cat.name)
                                }
                            >
                                <td><strong>#{cat.categoryId}</strong></td>
                                <td>{cat.parentCategoryId ?? '—'}</td>
                                <td><strong>{cat.name}</strong></td>
                                <td>{renderPathBreadcrumbs(cat.path)}</td>
                                <td onClick={(e) => e.stopPropagation()}>
                                    <div className="form-row" style={{ gap: '6px' }}>
                                        <button
                                            type="button"
                                            className="btn-secondary btn-sm"
                                            onClick={() =>
                                                loadChildrenByCategory(cat.categoryId, cat.path || '', cat.name)
                                            }
                                        >
                                            Діти
                                        </button>
                                        {cat.path && (
                                            <button
                                                type="button"
                                                className="btn-sm"
                                                onClick={() => handleNavigateSegment(cat.path)}
                                            >
                                                Піддерево
                                            </button>
                                        )}
                                    </div>
                                </td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                )}
            </div>
        </div>
    );
};

export default CategoriesPage;
