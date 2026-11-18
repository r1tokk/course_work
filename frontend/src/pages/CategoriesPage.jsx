import React, { useState } from 'react';
import { CategoryService } from '../api/apiServices';

const CategoriesPage = () => {
    const [parentId, setParentId] = useState('1');
    const [lquery, setLquery] = useState('IT.Databases.*');
    const [categories, setCategories] = useState([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const fetchChildren = async (e) => {
        e.preventDefault();
        if (!parentId) return;
        try {
            setLoading(true);
            setError(null);
            const res = await CategoryService.getChildren(parentId);
            setCategories(res.data);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoading(false);
        }
    };

    const fetchTree = async (e) => {
        e.preventDefault();
        if (!lquery.trim()) return;
        try {
            setLoading(true);
            setError(null);
            const res = await CategoryService.getSubTree(lquery);
            setCategories(res.data);
        } catch (err) {
            setError(err.response?.data?.message || err.message);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="page">
            <h1>Категорії та дерево (ltree)</h1>

            <div className="grid-2">
                <form onSubmit={fetchChildren} className="card">
                    <h3>Прямі підкатегорії (за ID)</h3>
                    <div className="form-row">
                        <input
                            type="number"
                            value={parentId}
                            onChange={(e) => setParentId(e.target.value)}
                            placeholder="ID батьківської категорії"
                        />
                        <button type="submit">Отримати дітей</button>
                    </div>
                </form>

                <form onSubmit={fetchTree} className="card">
                    <h3>Пошук піддерева (lquery)</h3>
                    <div className="form-row">
                        <input
                            type="text"
                            value={lquery}
                            onChange={(e) => setLquery(e.target.value)}
                            placeholder="IT.Databases.*"
                        />
                        <button type="submit">Знайти дерево</button>
                    </div>
                </form>
            </div>

            {error && <div className="error">Помилка: {error}</div>}
            {loading && <p>Завантаження...</p>}

            <div className="card">
                <h3>Результат ({categories.length})</h3>
                {categories.length === 0 ? (
                    <p className="muted">Список порожній</p>
                ) : (
                    <table>
                        <thead>
                        <tr>
                            <th>ID</th>
                            <th>Parent ID</th>
                            <th>Назва</th>
                            <th>Шлях (ltree)</th>
                        </tr>
                        </thead>
                        <tbody>
                        {categories.map((cat) => (
                            <tr key={cat.categoryId}>
                                <td>{cat.categoryId}</td>
                                <td>{cat.parentCategoryId ?? '—'}</td>
                                <td>{cat.name}</td>
                                <td><code>{cat.path}</code></td>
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