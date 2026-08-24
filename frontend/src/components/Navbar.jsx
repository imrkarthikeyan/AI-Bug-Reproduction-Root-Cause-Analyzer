import React from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { Bug, GitBranch, LayoutDashboard, PlusCircle, LogOut, Zap } from 'lucide-react';
import { bugApi } from '../api/client';

export default function Navbar({ user, onLogout }) {
  const navigate = useNavigate();
  const location = useLocation();

  const isActive = (path) => location.pathname === path;

  const handleQuickDemoBug = async () => {
    try {
      const res = await bugApi.createDemoTransferBug();
      navigate(`/bugs/${res.data.id}/analysis`);
    } catch (err) {
      console.error('Failed to create demo bug', err);
    }
  };

  return (
    <nav className="glass-panel sticky top-0 z-50 border-b border-gray-800 bg-dark-900/80 px-6 py-3">
      <div className="max-w-7xl mx-auto flex items-center justify-between">
        <Link to="/dashboard" className="flex items-center space-x-3 group">
          <div className="p-2 rounded-xl bg-gradient-to-tr from-indigo-600 to-purple-600 text-white shadow-lg group-hover:scale-105 transition-transform">
            <Bug className="w-6 h-6" />
          </div>
          <div>
            <span className="font-bold text-lg text-slate-100 tracking-tight">AI Bug Analyzer</span>
            <span className="ml-2 text-xs px-2 py-0.5 rounded-full bg-indigo-950 text-indigo-400 border border-indigo-800/50 font-mono">v1.0</span>
          </div>
        </Link>

        {user && (
          <div className="flex items-center space-x-6">
            <div className="flex space-x-1 bg-dark-800/80 p-1 rounded-xl border border-gray-800">
              <Link
                to="/dashboard"
                className={`flex items-center space-x-2 px-3 py-1.5 rounded-lg text-sm font-medium transition ${
                  isActive('/dashboard') ? 'bg-indigo-600 text-white shadow' : 'text-gray-400 hover:text-white'
                }`}
              >
                <LayoutDashboard className="w-4 h-4" />
                <span>Dashboard</span>
              </Link>
              <Link
                to="/repositories"
                className={`flex items-center space-x-2 px-3 py-1.5 rounded-lg text-sm font-medium transition ${
                  isActive('/repositories') ? 'bg-indigo-600 text-white shadow' : 'text-gray-400 hover:text-white'
                }`}
              >
                <GitBranch className="w-4 h-4" />
                <span>Repositories</span>
              </Link>
              <Link
                to="/bugs"
                className={`flex items-center space-x-2 px-3 py-1.5 rounded-lg text-sm font-medium transition ${
                  isActive('/bugs') ? 'bg-indigo-600 text-white shadow' : 'text-gray-400 hover:text-white'
                }`}
              >
                <Bug className="w-4 h-4" />
                <span>Bug Reports</span>
              </Link>
            </div>

            <div className="flex items-center space-x-3">
              <button
                onClick={handleQuickDemoBug}
                className="flex items-center space-x-2 px-3.5 py-1.5 rounded-xl bg-gradient-to-r from-amber-500 to-orange-600 text-white text-xs font-semibold hover:brightness-110 shadow-md transition"
              >
                <Zap className="w-3.5 h-3.5" />
                <span>Run Demo Bug</span>
              </button>

              <Link
                to="/bugs/new"
                className="flex items-center space-x-2 px-3.5 py-1.5 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold shadow transition"
              >
                <PlusCircle className="w-3.5 h-3.5" />
                <span>New Bug</span>
              </Link>

              <div className="h-4 w-px bg-gray-800"></div>

              <div className="flex items-center space-x-3">
                <span className="text-xs text-gray-400 font-mono hidden md:inline">{user.email}</span>
                <button
                  onClick={onLogout}
                  className="p-1.5 rounded-lg text-gray-400 hover:text-rose-400 hover:bg-gray-800 transition"
                  title="Logout"
                >
                  <LogOut className="w-4 h-4" />
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </nav>
  );
}
