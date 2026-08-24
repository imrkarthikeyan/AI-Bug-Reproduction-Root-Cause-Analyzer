import React from 'react';

export default function Card({ children, className = '', hover = false, onClick, ...props }) {
  return (
    <div
      onClick={onClick}
      className={`glass-panel rounded-2xl p-6 transition duration-200 ${
        hover ? 'hover:border-brand/40 hover:bg-surface-hover cursor-pointer' : ''
      } ${className}`}
      {...props}
    >
      {children}
    </div>
  );
}
