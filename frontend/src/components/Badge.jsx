import React from 'react';
import { ShieldCheck, Activity, AlertCircle, Clock, CheckCircle2 } from 'lucide-react';

export function StatusBadge({ status, className = '' }) {
  const getBadgeConfig = (st) => {
    switch (st) {
      case 'VERIFIED':
      case 'COMPLETED':
        return {
          bg: 'bg-status-successBg text-status-success border-status-successBorder',
          icon: ShieldCheck,
          label: 'VERIFIED FIX',
        };
      case 'REPRODUCED':
      case 'ROOT_CAUSE_FOUND':
      case 'FIX_GENERATED':
        return {
          bg: 'bg-status-warningBg text-status-warning border-status-warningBorder',
          icon: Activity,
          label: st === 'REPRODUCED' ? 'BUG REPRODUCED' : st.replace('_', ' '),
        };
      case 'FAILED':
      case 'REGRESSION_DETECTED':
        return {
          bg: 'bg-status-errorBg text-status-error border-status-errorBorder',
          icon: AlertCircle,
          label: st.replace('_', ' '),
        };
      case 'ANALYZING':
      case 'RUNNING':
      case 'TESTING':
      case 'VERIFYING':
        return {
          bg: 'bg-status-infoBg text-status-info border-status-infoBorder',
          icon: Clock,
          label: st,
        };
      default:
        return {
          bg: 'bg-surface-panel text-txt-secondary border-surface-border',
          icon: Clock,
          label: st || 'QUEUED',
        };
    }
  };

  const config = getBadgeConfig(status);
  const Icon = config.icon;

  return (
    <span
      className={`inline-flex items-center space-x-1.5 px-2.5 py-1 rounded-full text-xs font-mono font-semibold border ${config.bg} ${className}`}
    >
      <Icon className="w-3.5 h-3.5" />
      <span>{config.label}</span>
    </span>
  );
}

export function SeverityBadge({ severity }) {
  const styles = {
    CRITICAL: 'bg-status-errorBg text-status-error border-status-errorBorder',
    HIGH: 'bg-status-warningBg text-status-warning border-status-warningBorder',
    MEDIUM: 'bg-status-infoBg text-status-info border-status-infoBorder',
    LOW: 'bg-surface-panel text-txt-secondary border-surface-border',
  };

  return (
    <span className={`px-2.5 py-0.5 rounded-md text-[11px] font-mono font-bold border uppercase ${styles[severity] || styles.MEDIUM}`}>
      {severity || 'MEDIUM'}
    </span>
  );
}

export function LanguageBadge({ language }) {
  return (
    <span className="px-2 py-0.5 rounded-md text-[11px] font-mono font-medium bg-surface-panel text-brand border border-surface-border">
      {language || 'JAVA'}
    </span>
  );
}
