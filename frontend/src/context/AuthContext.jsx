import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { AuthService } from '../api/apiServices';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
    const [user, setUser] = useState(null);
    const [loading, setLoading] = useState(true);

    const logout = useCallback(() => {
        localStorage.removeItem('auth_token');
        setUser(null);
    }, []);

    useEffect(() => {
        const initAuth = async () => {
            const token = localStorage.getItem('auth_token');
            if (!token) {
                setLoading(false);
                return;
            }
            try {
                const res = await AuthService.me();
                setUser(res.data);
            } catch {
                localStorage.removeItem('auth_token');
                setUser(null);
            } finally {
                setLoading(false);
            }
        };
        initAuth();
    }, []);

    const login = async (identifier, password) => {
        const res = await AuthService.login(identifier, password);
        localStorage.setItem('auth_token', res.data.token);
        setUser(res.data.user);
        return res.data.user;
    };

    const register = async (username, email, password) => {
        const res = await AuthService.register(username, email, password);
        localStorage.setItem('auth_token', res.data.token);
        setUser(res.data.user);
        return res.data.user;
    };

    const isAuthenticated = Boolean(user);
    const isAdmin = user?.userGroup === 'ADMIN';

    return (
        <AuthContext.Provider
            value={{ user, loading, isAuthenticated, isAdmin, login, register, logout }}
        >
            {children}
        </AuthContext.Provider>
    );
};

export const useAuth = () => useContext(AuthContext);