import React, { useState } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Sidebar from './components/Sidebar';
import Header from './components/Header';
import Login from './pages/Login';
import Register from './pages/Register';
import Dashboard from './pages/Dashboard';
import Repositories from './pages/Repositories';
import Bugs from './pages/Bugs';
import NewBug from './pages/NewBug';
import AnalysisDashboard from './pages/AnalysisDashboard';

export default function App() {
  const [user, setUser] = useState(() => {
    const token = localStorage.getItem('token');
    const email = localStorage.getItem('user_email');
    return token && email ? { token, email } : null;
  });

  const handleLogin = (data) => {
    localStorage.setItem('token', data.token);
    localStorage.setItem('user_email', data.email);
    setUser({ token: data.token, email: data.email });
  };

  const handleLogout = () => {
    localStorage.clear();
    setUser(null);
  };

  return (
    <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <div className="min-h-screen bg-surface-bg text-txt-primary font-sans flex flex-col antialiased selection:bg-brand selection:text-txt-dark">
        {user ? (
          /* Authenticated Application Shell (Sidebar + Header + Page View) */
          <div className="flex h-screen overflow-hidden">
            <Sidebar user={user} onLogout={handleLogout} />
            <div className="flex-1 flex flex-col min-w-0 overflow-hidden">
              <Header user={user} />
              <main className="flex-1 overflow-y-auto bg-surface-bg p-4 sm:p-6 lg:p-8">
                <Routes>
                  <Route path="/dashboard" element={<Dashboard />} />
                  <Route path="/repositories" element={<Repositories />} />
                  <Route path="/bugs" element={<Bugs />} />
                  <Route path="/bugs/new" element={<NewBug />} />
                  <Route path="/bugs/:id/analysis" element={<AnalysisDashboard />} />
                  <Route path="*" element={<Navigate to="/dashboard" />} />
                </Routes>
              </main>
            </div>
          </div>
        ) : (
          /* Unauthenticated Auth View */
          <main className="flex-1 flex items-center justify-center min-h-screen bg-surface-bg p-4">
            <Routes>
              <Route path="/login" element={<Login onLogin={handleLogin} />} />
              <Route path="/register" element={<Register onLogin={handleLogin} />} />
              <Route path="*" element={<Navigate to="/login" />} />
            </Routes>
          </main>
        )}
      </div>
    </BrowserRouter>
  );
}
