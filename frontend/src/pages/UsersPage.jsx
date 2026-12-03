import { useState } from 'react';
import { Link } from 'react-router-dom';
import { UserService, DocumentService } from '../api/apiServices';
import { BlockItemView } from '../components/DocumentContentView';
import { formatUkDateTime, parseJsonProperties } from '../utils/documentFormatters';

const getStatusBadgeClass = (status) => {
    if (!status) return 'badge';
    const normalized = String(status).toLowerCase();
    if (normalized === 'published' || normalized === 'active') return 'badge badge-success';
    if (normalized === 'draft' || normalized === 'archived') return 'badge badge-warn';
    return 'badge';
};

const UsersPage = ({ embedded = false }) => {
    // Створення нового користувача (включно з ADMIN) адміністратором
    const [newUsername, setNewUsername] = useState('');
    const [newEmail, setNewEmail] = useState('');
    const [newPassword, setNewPassword] = useState('');
    const [newUserGroup, setNewUserGroup] = useState('USER');
    const [creatingUser, setCreatingUser] = useState(false);
    const [createError, setCreateError] = useState(null);
    const [createSuccess, setCreateSuccess] = useState(null);

    // Пошук за Email та ім'ям
    const [email, setEmail] = useState('');
    const [username, setUsername] = useState('');
    const [foundUsers, setFoundUsers] = useState([]);
    const [searching, setSearching] = useState(false);
    const [hasSearched, setHasSearched] = useState(false);
    const [error, setError] = useState(null);

    // Обраний користувач та його документи
    const [selectedUser, setSelectedUser] = useState(null);
    const [userDocs, setUserDocs] = useState([]);
    const [loadingDocs, setLoadingDocs] = useState(false);
    const [docsError, setDocsError] = useState(null);

    const [expandedDocIds, setExpandedDocIds] = useState({});
    const [blocksByDocId, setBlocksByDocId] = useState({});
    const [loadingBlocksById, setLoadingBlocksById] = useState({});

    const resetSelection = () => {
        setSelectedUser(null);
        setUserDocs([]);
        setDocsError(null);
        setExpandedDocIds({});
    };

    const handleCreateUser = async (e) => {
        e.preventDefault();
        setCreateError(null);
        setCreateSuccess(null);

        if (newPassword.length < 6) {
            setCreateError('Пароль повинен містити щонайменше 6 символів');
            return;
        }

        try {
            setCreatingUser(true);
            const res = await UserService.createUser({
                username: newUsername.trim(),
                email: newEmail.trim(),
                password: newPassword,
                userGroup: newUserGroup,
            });

            const created = res.data;
            setCreateSuccess(
                `Користувача «${created.username}» (${created.email}) із групою ${created.userGroup} успішно створено.`
            );
            setNewUsername('');
            setNewEmail('');
            setNewPassword('');
            setNewUserGroup('USER');

            setFoundUsers((prev) => [
                created,
                ...prev.filter((u) => u.userId !== created.userId),
            ]);
        } catch (err) {
            setCreateError(err.response?.data?.message || err.message);
        } finally {
            setCreatingUser(false);
        }
    };

    const handleSearchByEmail = async (e) => {
        e.preventDefault();
        if (!email.trim()) return;
        try {
            setSearching(true);
            setError(null);
            setHasSearched(true);
            resetSelection();
            const res = await UserService.searchByEmail(email.trim());
            const list = res.data || [];
            setFoundUsers(list);
            if (list.length === 0) {
                setError('Користувачів із таким Email не знайдено');
            }
        } catch (err) {
            setFoundUsers([]);
            setError(err.response?.data?.message || 'Помилка пошуку за Email');
        } finally {
            setSearching(false);
        }
    };

    const handleSearchByUsername = async (e) => {
        e.preventDefault();
        if (!username.trim()) return;
        try {
            setSearching(true);
            setError(null);
            setHasSearched(true);
            resetSelection();
            const res = await UserService.searchByUsername(username.trim());
            const list = res.data || [];
            setFoundUsers(list);
            if (list.length === 0) {
                setError('Користувачів із таким ім’ям не знайдено');
            }
        } catch (err) {
            setFoundUsers([]);
            setError(err.response?.data?.message || 'Помилка пошуку за ім’ям');
        } finally {
            setSearching(false);
        }
    };

    const handleSelectUser = async (user) => {
        if (selectedUser?.userId === user.userId) {
            resetSelection();
            return;
        }
        try {
            setSelectedUser(user);
            setLoadingDocs(true);
            setDocsError(null);
            setExpandedDocIds({});
            const res = await DocumentService.getByAuthor(user.userId);
            setUserDocs(res.data || []);
        } catch (err) {
            setUserDocs([]);
            setDocsError(err.response?.data?.message || err.message);
        } finally {
            setLoadingDocs(false);
        }
    };

    const handleToggleDocBlocks = async (docId) => {
        const willExpand = !expandedDocIds[docId];
        setExpandedDocIds((prev) => ({ ...prev, [docId]: willExpand }));

        if (willExpand && !blocksByDocId[docId] && !loadingBlocksById[docId]) {
            try {
                setLoadingBlocksById((prev) => ({ ...prev, [docId]: true }));
                const res = await DocumentService.getDocumentBlocks(docId);
                setBlocksByDocId((prev) => ({ ...prev, [docId]: res.data || [] }));
            } finally {
                setLoadingBlocksById((prev) => ({ ...prev, [docId]: false }));
            }
        }
    };

    return (
        <div className={embedded ? '' : 'page'}>
            {!embedded && <h1>Користувачі</h1>}

            {/* Форма створення користувача для адміністратора */}
            <form onSubmit={handleCreateUser} className="card">
                <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                    <h3 style={{ margin: 0 }}>Створення нового користувача (USER / ADMIN)</h3>
                    <span className="muted" style={{ fontSize: '12px' }}>
                        Створення акаунтів із роллю ADMIN доступне виключно в Адмін-панелі
                    </span>
                </div>

                {createError && <div className="error">{createError}</div>}
                {createSuccess && <div className="success">{createSuccess}</div>}

                <div className="form-row">
                    <input
                        type="text"
                        value={newUsername}
                        onChange={(e) => setNewUsername(e.target.value)}
                        placeholder="Ім’я користувача (username)"
                        required
                    />
                    <input
                        type="email"
                        value={newEmail}
                        onChange={(e) => setNewEmail(e.target.value)}
                        placeholder="Email (user@example.com)"
                        required
                    />
                    <input
                        type="password"
                        value={newPassword}
                        onChange={(e) => setNewPassword(e.target.value)}
                        placeholder="Пароль (мін. 6 символів)"
                        minLength={6}
                        required
                    />
                    <select
                        value={newUserGroup}
                        onChange={(e) => setNewUserGroup(e.target.value)}
                        style={{ flex: 'none', width: '170px' }}
                    >
                        <option value="USER">Група: USER</option>
                        <option value="ADMIN">Група: ADMIN</option>
                    </select>
                    <button
                        type="submit"
                        disabled={creatingUser || !newUsername.trim() || !newEmail.trim() || newPassword.length < 6}
                    >
                        {creatingUser ? 'Створення...' : 'Створити акаунт'}
                    </button>
                </div>
            </form>

            <div className="grid-2">
                <form onSubmit={handleSearchByEmail} className="card">
                    <h3>Пошук за Email</h3>
                    <div className="form-row">
                        <input
                            type="text"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            placeholder="user@example.com"
                        />
                        <button type="submit" disabled={searching || !email.trim()}>
                            Знайти
                        </button>
                    </div>
                </form>

                <form onSubmit={handleSearchByUsername} className="card">
                    <h3>Пошук за ім’ям</h3>
                    <div className="form-row">
                        <input
                            type="text"
                            value={username}
                            onChange={(e) => setUsername(e.target.value)}
                            placeholder="Введіть ім’я користувача (username)..."
                        />
                        <button type="submit" disabled={searching || !username.trim()}>
                            Знайти
                        </button>
                    </div>
                </form>
            </div>

            {error && <div className="error">{error}</div>}
            {searching && <p className="muted">Пошук користувачів...</p>}

            {foundUsers.length > 0 && (
                <section className="card">
                    <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                        <h3 style={{ margin: 0 }}>Знайдені користувачі ({foundUsers.length})</h3>
                        <span className="muted" style={{ fontSize: '13px' }}>
                            Натисніть на користувача, щоб переглянути пов’язані з ним документи
                        </span>
                    </div>

                    <table>
                        <thead>
                        <tr>
                            <th>Ім’я (Username)</th>
                            <th>Email</th>
                            <th>Група</th>
                            <th>Створено</th>
                            <th>Дія</th>
                        </tr>
                        </thead>
                        <tbody>
                        {foundUsers.map((u) => {
                            const isSelected = selectedUser?.userId === u.userId;
                            return (
                                <tr
                                    key={u.userId}
                                    onClick={() => handleSelectUser(u)}
                                    className={`user-row-clickable ${isSelected ? 'user-row-selected' : ''}`}
                                >
                                    <td><strong>{u.username}</strong></td>
                                    <td>{u.email}</td>
                                    <td>
                                        <span className={`badge ${u.userGroup === 'ADMIN' ? 'badge-warn' : ''}`}>
                                            {u.userGroup}
                                        </span>
                                    </td>
                                    <td>{formatUkDateTime(u.createdAt)}</td>
                                    <td>
                                        <span className={`badge ${isSelected ? 'badge-success' : ''}`}>
                                            {isSelected ? 'Документи відкрито' : 'Показати документи'}
                                        </span>
                                    </td>
                                </tr>
                            );
                        })}
                        </tbody>
                    </table>
                </section>
            )}

            {hasSearched && !searching && foundUsers.length === 0 && !error && (
                <div className="card">
                    <p className="muted" style={{ margin: 0 }}>Користувачів не знайдено.</p>
                </div>
            )}

            {selectedUser && (
                <section className="card">
                    <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                        <div>
                            <h3 style={{ margin: 0 }}>
                                Документи користувача {selectedUser.username} ({userDocs.length})
                            </h3>
                            <div className="muted" style={{ fontSize: '13px', marginTop: '4px' }}>
                                Email: {selectedUser.email} | Група: <strong>{selectedUser.userGroup}</strong>
                            </div>
                        </div>

                        <button type="button" className="btn-secondary" onClick={resetSelection}>
                            Закрити
                        </button>
                    </div>

                    {docsError && <div className="error">Помилка завантаження документів: {docsError}</div>}

                    {loadingDocs ? (
                        <p className="muted" style={{ margin: 0 }}>Завантаження документів користувача...</p>
                    ) : userDocs.length === 0 ? (
                        <p className="muted" style={{ margin: 0 }}>
                            З цим користувачем не пов’язано жодного документа.
                        </p>
                    ) : (
                        userDocs.map((doc) => {
                            const docId = doc.documentId;
                            const isExpanded = Boolean(expandedDocIds[docId]);
                            const blocks = blocksByDocId[docId] || [];
                            const isLoadingBlocks = Boolean(loadingBlocksById[docId]);
                            const statusVal = parseJsonProperties(doc.properties)?.status;

                            return (
                                <div key={docId} className="benchmark-section">
                                    <div className="card-header" style={{ flexWrap: 'wrap', gap: '8px' }}>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                                            <span className="badge">#{docId}</span>
                                            <Link
                                                to={`/documents/${docId}`}
                                                style={{
                                                    fontSize: '16px',
                                                    fontWeight: 600,
                                                    color: '#111827',
                                                    textDecoration: 'none',
                                                }}
                                            >
                                                {doc.title || `Документ #${docId}`}
                                            </Link>
                                            {statusVal && (
                                                <span className={getStatusBadgeClass(statusVal)}>
                                                    {String(statusVal)}
                                                </span>
                                            )}
                                        </div>

                                        <div className="form-row">
                                            <button
                                                type="button"
                                                className="btn-secondary"
                                                onClick={() => handleToggleDocBlocks(docId)}
                                            >
                                                {isExpanded ? 'Сховати вміст' : 'Переглянути вміст'}
                                            </button>
                                            <Link to={`/documents/${docId}`} className="btn-link">
                                                Відкрити картку →
                                            </Link>
                                        </div>
                                    </div>

                                    <div className="muted" style={{ fontSize: '12px' }}>
                                        Категорія ID: <strong>{doc.categoryId ?? '—'}</strong>
                                        {' | '}
                                        Створено: {formatUkDateTime(doc.createdAt)}
                                        {doc.updatedAt && ` | Оновлено: ${formatUkDateTime(doc.updatedAt)}`}
                                    </div>

                                    {isExpanded && (
                                        <div style={{ marginTop: '10px' }}>
                                            {isLoadingBlocks ? (
                                                <p className="muted" style={{ margin: 0 }}>
                                                    Завантаження блоків вмісту...
                                                </p>
                                            ) : blocks.length === 0 ? (
                                                <p className="muted" style={{ margin: 0 }}>
                                                    Блоки вмісту відсутні.
                                                </p>
                                            ) : (
                                                blocks.map((block) => (
                                                    <BlockItemView key={block.blockId} block={block} />
                                                ))
                                            )}
                                        </div>
                                    )}
                                </div>
                            );
                        })
                    )}
                </section>
            )}
        </div>
    );
};

export default UsersPage;
