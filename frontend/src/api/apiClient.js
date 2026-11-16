import axios from 'axios';

const baseURL = import.meta.env.API_URL || 'http://localhost:8080/api/v1';

const apiClient = axios.create({
    baseURL,
    headers: {
        'Content-Type': 'application/json',
    },
});

export default apiClient;