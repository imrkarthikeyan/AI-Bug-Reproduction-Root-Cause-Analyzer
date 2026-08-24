import React from 'react';
import { Bug, AlertCircle } from 'lucide-react';
import Button from './Button';

export function EmptyState({
  title = 'No data found',
  description = 'There are no items to display right now.',
  actionLabel,
  onAction,
  icon: Icon = Bug,
}) {
  return (
    <div className="text-center py-12 px-6 glass-panel rounded-2xl border border-surface-border flex flex-col items-center justify-center space-y-4">
      <div className="p-4 rounded-2xl bg-surface-hover text-brand border border-surface-border">
        <Icon className="w-8 h-8" />
      </div>
      <div className="max-w-sm space-y-1">
        <h3 className="text-base font-bold text-txt-primary">{title}</h3>
        <p className="text-xs text-txt-muted">{description}</p>
      </div>
      {actionLabel && onAction && (
        <Button variant="primary" size="sm" onClick={onAction}>
          {actionLabel}
        </Button>
      )}
    </div>
  );
}

export function ErrorState({ message = 'An unexpected error occurred.', onRetry }) {
  return (
    <div className="p-4 rounded-xl bg-status-errorBg border border-status-errorBorder text-status-error flex items-center justify-between">
      <div className="flex items-center space-x-3 text-sm">
        <AlertCircle className="w-5 h-5 shrink-0" />
        <span>{message}</span>
      </div>
      {onRetry && (
        <button
          onClick={onRetry}
          className="text-xs font-semibold underline hover:text-txt-primary"
        >
          Retry
        </button>
      )}
    </div>
  );
}
