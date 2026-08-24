import React from 'react';
import { useLocation, Link } from 'react-router-dom';
import { ShieldCheck, Terminal, Cpu } from 'lucide-react';

export default function Header({ user }) {
  const location = useLocation();

  const getBreadcrumb = (path) => {
    if (path.startsWith('/dashboard')) return { title: 'Dashboard', subtitle: 'Autonomous Debugging Platform Overview' };
    if (path.startsWith('/repositories')) return { title: 'Repositories', subtitle: 'Connected Git Repositories Hub' };
    if (path === '/bugs/new') return { title: 'New Investigation', subtitle: 'Submit Bug Report for AST & Sandbox Analysis' };
    if (path.startsWith('/bugs/') && path.includes('/analysis')) return { title: 'Analysis Control Center', subtitle: 'Live Pipeline & Sandbox Execution' };
    if (path.startsWith('/bugs')) return { title: 'Investigations', subtitle: 'AI Bug Reproduction Reports' };
    return { title: 'AI Bug Analyzer', subtitle: 'Empirical AI Debugging Sandbox' };
  };

  const { title, subtitle } = getBreadcrumb(location.pathname);

  return (
    <header className="h-16 bg-surface-panel/80 backdrop-blur-md border-b border-surface-border px-6 flex items-center justify-between sticky top-0 z-20">
      <div>
        <h2 className="text-base font-bold text-txt-primary leading-tight">{title}</h2>
        <p className="text-xs text-txt-muted hidden sm:block">{subtitle}</p>
      </div>

      <div className="flex items-center space-x-4">
        <div className="hidden md:flex items-center space-x-2 px-3 py-1 rounded-full bg-surface-bg border border-surface-border text-xs text-txt-secondary font-mono">
          <Cpu className="w-3.5 h-3.5 text-brand" />
          <span>Gemini 1.5 Pro</span>
          <span className="text-surface-border">•</span>
          <span className="text-status-success font-semibold">Docker Sandbox Active</span>
        </div>

        {user && (
          <div className="flex items-center space-x-2 border-l border-surface-border pl-4">
            <div className="w-8 h-8 rounded-full bg-brand/20 border border-brand/40 text-brand flex items-center justify-center font-bold text-xs">
              {user.email ? user.email.charAt(0).toUpperCase() : 'U'}
            </div>
          </div>
        )}
      </div>
    </header>
  );
}
