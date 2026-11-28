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
    getUser: (id) => apiClient.get(`/users/${id}`),
    getUserByEmail: (email) => apiClient.get('/users/by-email', { params: { email } }),
};

export const AuditLogService = {
    getLogs: (start, end) => apiClient.get('/audit-logs', { params: { start, end } }),
};

export const SearchService = {
    search: (query, userId = null) =>
        apiClient.get('/search', { params: { query, ...(userId && { userId }) } }),
};

export const DocumentService = {
    getDocument: (id) => apiClient.get(`/documents/${id}`),
    getDocumentBlocks: (id) => apiClient.get(`/documents/${id}/blocks`),
    searchByMetadata: (json) => apiClient.get('/documents/search-meta', { params: { json } }),
};

export const CategoryService = {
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

export const AuthService = {
    login: (identifier, password) =>
        apiClient.post('/auth/login', { identifier, password }),
    register: (username, email, password) =>
        apiClient.post('/auth/register', { username, email, password }),
    me: () => apiClient.get('/auth/me'),
};