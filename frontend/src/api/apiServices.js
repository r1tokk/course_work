import apiClient from './apiClient';

export const DocumentLinkService = {
    getIncoming: (targetDocId) => apiClient.get(`/links/incoming/${targetDocId}`),
    getOutgoing: (sourceDocId) => apiClient.get(`/links/outgoing/${sourceDocId}`),
    createLink: (sourceId, targetId, type) =>
        apiClient.post('/links', null, { params: { sourceId, targetId, type } }),
};

export const TagService = {
    getAllTags: () => apiClient.get('/tags'),
    getTagsForDocument: (documentId) => apiClient.get(`/tags/document/${documentId}`),
    assignTag: (documentId, tagId) => apiClient.post(`/tags/document/${documentId}/${tagId}`),
};

export const AttachmentService = {
    getForDocument: (documentId) => apiClient.get(`/attachments/document/${documentId}`),
    getPdfsForDocument: (documentId) => apiClient.get(`/attachments/document/${documentId}/pdfs`),
};

export const UserService = {
    createUser: (payload) => apiClient.post('/users', payload),
    getUser: (id) => apiClient.get(`/users/${id}`),
    getUserByEmail: (email) => apiClient.get('/users/by-email', { params: { email } }),
    getUserByUsername: (username) => apiClient.get('/users/by-username', { params: { username } }),
    searchByEmail: (email) => apiClient.get('/users/search', { params: { email } }),
    searchByUsername: (username) => apiClient.get('/users/search', { params: { username } }),
};

export const AuditLogService = {
    getLogs: (start, end) => apiClient.get('/audit-logs', { params: { start, end } }),
    getForDocument: (documentId) => apiClient.get(`/audit-logs/document/${documentId}`),
};

export const SearchService = {
    search: (query, userId = null) =>
        apiClient.get('/search', { params: { query, ...(userId && { userId }) } }),
};

export const DocumentService = {
    createDocument: (payload) => apiClient.post('/documents', payload),
    updateDocument: (id, payload) => apiClient.put(`/documents/${id}`, payload),
    getMyDocuments: () => apiClient.get('/documents/my'),
    getByAuthor: (authorId) => apiClient.get(`/documents/author/${authorId}`),
    getDocument: (id) => apiClient.get(`/documents/${id}`),
    getDocumentBlocks: (id) => apiClient.get(`/documents/${id}/blocks`),
    searchByMetadata: (json) => apiClient.get('/documents/search-meta', { params: { json } }),
};

export const CategoryService = {
    getAll: () => apiClient.get('/categories'),
    getChildren: (id) => apiClient.get(`/categories/${id}/children`),
    getSubTree: (lquery) => apiClient.get('/categories/tree', { params: { lquery } }),
};

export const BenchmarkService = {
    getScenarios: () => apiClient.get('/benchmarks/scenarios'),
    runScenario: (scenario, params = {}) =>
        apiClient.get(`/benchmarks/run/${scenario}`, { params }),
    runAll: (paramsOrIterations = 5, includeExplain = true) => {
        const params =
            typeof paramsOrIterations === 'object' && paramsOrIterations !== null
                ? paramsOrIterations
                : { iterations: paramsOrIterations, includeExplain };
        return apiClient.get('/benchmarks/run-all', { params });
    },
};

export const AdminService = {
    getServerInfo: () => apiClient.get('/admin/server-info'),
};

export const IndexService = {
    getAll: () => apiClient.get('/indexes'),
    ensureAll: () => apiClient.post('/indexes/ensure'),
};

export const AuthService = {
    login: (identifier, password) =>
        apiClient.post('/auth/login', { identifier, password }),
    register: (username, email, password) =>
        apiClient.post('/auth/register', { username, email, password }),
    me: () => apiClient.get('/auth/me'),
};