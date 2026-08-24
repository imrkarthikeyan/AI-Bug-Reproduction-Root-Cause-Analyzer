import React from 'react';

export function Skeleton({ className = '' }) {
  return <div className={`animate-pulse bg-surface-hover rounded-xl ${className}`} />;
}

export function TableSkeleton({ rows = 5 }) {
  return (
    <div className="space-y-3 w-full">
      {Array.from({ length: rows }).map((_, i) => (
        <div key={i} className="flex items-center justify-between p-4 bg-surface-panel rounded-xl border border-surface-border">
          <div className="space-y-2 flex-1 max-w-md">
            <Skeleton className="h-4 w-3/4" />
            <Skeleton className="h-3 w-1/2" />
          </div>
          <Skeleton className="h-6 w-24 rounded-full" />
        </div>
      ))}
    </div>
  );
}
