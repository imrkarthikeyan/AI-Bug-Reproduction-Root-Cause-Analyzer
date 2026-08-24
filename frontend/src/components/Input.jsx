import React from 'react';

export function Input({ label, error, helperText, icon: Icon, className = '', ...props }) {
  return (
    <div className="space-y-1.5 w-full">
      {label && (
        <label className="block text-xs font-semibold text-txt-secondary uppercase tracking-wider">
          {label}
        </label>
      )}
      <div className="relative">
        {Icon && (
          <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-txt-muted">
            <Icon className="w-4 h-4" />
          </div>
        )}
        <input
          className={`w-full bg-surface-bg border ${
            error ? 'border-status-error' : 'border-surface-border'
          } rounded-xl ${
            Icon ? 'pl-10' : 'px-3.5'
          } pr-3.5 py-2.5 text-sm text-txt-primary placeholder-txt-muted focus:outline-none focus:border-brand focus:ring-1 focus:ring-brand/30 transition duration-150 ${className}`}
          {...props}
        />
      </div>
      {error && <p className="text-xs text-status-error font-medium mt-1">{error}</p>}
      {helperText && !error && <p className="text-xs text-txt-muted mt-1">{helperText}</p>}
    </div>
  );
}

export function Textarea({ label, error, helperText, className = '', ...props }) {
  return (
    <div className="space-y-1.5 w-full">
      {label && (
        <label className="block text-xs font-semibold text-txt-secondary uppercase tracking-wider">
          {label}
        </label>
      )}
      <textarea
        className={`w-full bg-surface-bg border ${
          error ? 'border-status-error' : 'border-surface-border'
        } rounded-xl px-3.5 py-2.5 text-sm text-txt-primary placeholder-txt-muted focus:outline-none focus:border-brand focus:ring-1 focus:ring-brand/30 transition duration-150 ${className}`}
        {...props}
      />
      {error && <p className="text-xs text-status-error font-medium mt-1">{error}</p>}
      {helperText && !error && <p className="text-xs text-txt-muted mt-1">{helperText}</p>}
    </div>
  );
}

export function Select({ label, error, children, className = '', ...props }) {
  return (
    <div className="space-y-1.5 w-full">
      {label && (
        <label className="block text-xs font-semibold text-txt-secondary uppercase tracking-wider">
          {label}
        </label>
      )}
      <select
        className={`w-full bg-surface-bg border ${
          error ? 'border-status-error' : 'border-surface-border'
        } rounded-xl px-3.5 py-2.5 text-sm text-txt-primary focus:outline-none focus:border-brand focus:ring-1 focus:ring-brand/30 transition duration-150 ${className}`}
        {...props}
      >
        {children}
      </select>
      {error && <p className="text-xs text-status-error font-medium mt-1">{error}</p>}
    </div>
  );
}
