import React, { useState } from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  GitBranch,
  Bug,
  PlusCircle,
  LogOut,
  ChevronLeft,
  ChevronRight,
  ShieldCheck,
  Cpu,
} from 'lucide-react';

export default function Sidebar({ user, onLogout }) {
  const [collapsed, setCollapsed] = useState(false);

  const navItems = [
    { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { to: '/repositories', label: 'Repositories', icon: GitBranch },
    { to: '/bugs', label: 'Investigations', icon: Bug },
    { to: '/bugs/new', label: 'New Investigation', icon: PlusCircle },
  ];

  return (
    <aside
      className={`relative bg-surface-panel border-r border-surface-border flex flex-col justify-between transition-all duration-300 z-30 shrink-0 ${
        collapsed ? 'w-20' : 'w-64'
      }`}
    >
      {/* Collapse Toggle Button */}
      <button
        onClick={() => setCollapsed(!collapsed)}
        className="absolute -right-3 top-7 p-1 rounded-full bg-surface-panel border border-surface-border text-txt-muted hover:text-brand hover:border-brand transition shadow-md z-40"
        title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
      >
        {collapsed ? <ChevronRight className="w-3.5 h-3.5" /> : <ChevronLeft className="w-3.5 h-3.5" />}
      </button>

      <div>
        {/* Logo & Product Brand */}
        <div className="p-5 flex items-center space-x-3 border-b border-surface-border">
          <div className="p-2.5 rounded-xl bg-brand text-txt-dark font-bold shadow-brand-glow shrink-0">
            <Cpu className="w-5 h-5" />
          </div>
          {!collapsed && (
            <div className="truncate">
              <h1 className="font-extrabold text-sm text-txt-primary tracking-tight leading-none">
                AI Bug Analyzer
              </h1>
              <span className="text-[10px] font-mono font-medium text-brand">AUTONOMOUS DEBUG</span>
            </div>
          )}
        </div>

        {/* Navigation Section */}
        <nav className="p-3 space-y-1 mt-2">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `flex items-center space-x-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition duration-150 ${
                    isActive
                      ? 'bg-brand/10 text-brand border border-brand/20 shadow-sm'
                      : 'text-txt-secondary hover:text-txt-primary hover:bg-surface-hover'
                  } ${collapsed ? 'justify-center px-0' : ''}`
                }
                title={collapsed ? item.label : undefined}
              >
                <Icon className="w-5 h-5 shrink-0" />
                {!collapsed && <span>{item.label}</span>}
              </NavLink>
            );
          })}
        </nav>
      </div>

      {/* Bottom User Account Section */}
      <div className="p-3 border-t border-surface-border">
        {user ? (
          <div className={`p-2.5 rounded-xl bg-surface-bg border border-surface-border flex items-center ${collapsed ? 'justify-center' : 'justify-between'}`}>
            {!collapsed && (
              <div className="truncate pr-2">
                <p className="text-xs font-semibold text-txt-primary truncate">{user.email}</p>
                <div className="flex items-center space-x-1 mt-0.5">
                  <span className="w-1.5 h-1.5 rounded-full bg-status-success inline-block"></span>
                  <span className="text-[10px] font-mono text-txt-muted">Sandbox Active</span>
                </div>
              </div>
            )}
            <button
              onClick={onLogout}
              className="p-1.5 rounded-lg text-txt-muted hover:text-status-error hover:bg-status-errorBg/30 transition shrink-0"
              title="Sign Out"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        ) : null}
      </div>
    </aside>
  );
}
