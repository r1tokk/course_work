import axios from 'axios';

const baseURL = import.meta.env.API_URL || 'http://localhost:8080/api/v1';

const apiClient = axios.create({
    baseURL,
    headers: {
        'Content-Type': 'application/json',
    },
});

const notifyBackendServer = (response) => {
    const backendServer = response?.headers?.['x-backend-server'];
    if (backendServer) {
        sessionStorage.setItem('last_backend_server', backendServer);
        window.dispatchEvent(new CustomEvent('backend-server-updated', { detail: backendServer }));
    }
};

apiClient.interceptors.request.use((config) => {
    const token = localStorage.getItem('auth_token');
    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});

apiClient.interceptors.response.use(
    (response) => {
        notifyBackendServer(response);
        return response;
    },
    (error) => {
        notifyBackendServer(error?.response);
        return Promise.reject(error);
    }
);

export default apiClient;
