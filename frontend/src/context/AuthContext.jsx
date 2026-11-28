import React, { createContext, useContext, useState, useEffect } from 'react';
import { api } from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    // Check saved session in localStorage
    const savedToken = localStorage.getItem('starlight_jwt_token');
    const savedUser = localStorage.getItem('starlight_user');

    if (savedToken && savedUser) {
      try {
        setToken(savedToken);
        setUser(JSON.parse(savedUser));
      } catch (e) {
        localStorage.removeItem('starlight_jwt_token');
        localStorage.removeItem('starlight_user');
      }
    }
    setLoading(false);
  }, []);

  const login = async (usernameOrEmail, password) => {
    const response = await api.auth.login(usernameOrEmail, password);
    const { token: jwtToken, user: userProfile } = response;

    setToken(jwtToken);
    setUser(userProfile);
    localStorage.setItem('starlight_jwt_token', jwtToken);
    localStorage.setItem('starlight_user', JSON.stringify(userProfile));
    return userProfile;
  };

  const register = async (userData) => {
    const response = await api.auth.register(userData);
    const { token: jwtToken, user: userProfile } = response;

    setToken(jwtToken);
    setUser(userProfile);
    localStorage.setItem('starlight_jwt_token', jwtToken);
    localStorage.setItem('starlight_user', JSON.stringify(userProfile));
    return userProfile;
  };

  const logout = () => {
    setToken(null);
    setUser(null);
    localStorage.removeItem('starlight_jwt_token');
    localStorage.removeItem('starlight_user');
  };

  const hasRole = (...roles) => {
    if (!user || !user.role) return false;
    return roles.includes(user.role);
  };

  const value = {
    user,
    token,
    loading,
    isAuthenticated: !!token,
    isAdmin: user?.role === 'ADMIN',
    isStaff: user?.role === 'STAFF' || user?.role === 'ADMIN',
    isGuest: user?.role === 'GUEST',
    login,
    register,
    logout,
    hasRole,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
