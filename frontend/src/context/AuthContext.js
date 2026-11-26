import React, { createContext, useContext, useState } from 'react';

const AuthContext = createContext();

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

export const AuthProvider = ({ children }) => {
  // Read the stored session synchronously so the first render already knows who is logged in.
  // (Loading it in an effect made protected pages redirect to /login on every page refresh.)
  const [user, setUser] = useState(() => {
    const storedUser = localStorage.getItem('userInfo') || localStorage.getItem('snuggleReadUser');
    if (!storedUser) return null;
    try {
      return JSON.parse(storedUser);
    } catch (error) {
      console.error('Error parsing stored user:', error);
      localStorage.removeItem('userInfo');
      localStorage.removeItem('snuggleReadUser');
      return null;
    }
  });
  const loading = false;

  const login = (userData) => {
    // login(null) is used to sign out (e.g. after deactivating an account)
    if (!userData) {
      logout();
      return;
    }
    setUser(userData);
    localStorage.setItem('userInfo', JSON.stringify(userData));
  };

  const logout = () => {
    setUser(null);
    localStorage.removeItem('userInfo');
    localStorage.removeItem('authToken');
  };

  const isAdmin = () => {
    return user && (user.role === 'ADMIN' || user.role === 'ADMINISTRATOR');
  };

  const isAuthenticated = () => {
    return user !== null;
  };

  const value = {
    user,
    login,
    logout,
    isAdmin,
    isAuthenticated,
    loading
  };

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
};