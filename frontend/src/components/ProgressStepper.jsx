import React from 'react';
import { CheckCircle2, Clock, AlertCircle, Cpu } from 'lucide-react';

export default function ProgressStepper({ currentStage, isFailed }) {
  const stages = [
    { key: 'CLONING_REPOSITORY', label: 'Repo Clone', fullLabel: 'Repository Cloned' },
    { key: 'DETECTING_PROJECT', label: 'Detection', fullLabel: 'Project Profile Detected' },
    { key: 'PARSING_SOURCE', label: 'AST Parse', fullLabel: 'Multi-Language AST Parsed' },
    { key: 'CLASSIFYING_BUG', label: 'AI Classify', fullLabel: 'Gemini Bug Classified' },
    { key: 'GENERATING_TEST', label: 'Test Gen', fullLabel: 'Reproduction Test Generated' },
    { key: 'EXECUTING_TEST', label: 'Sandbox', fullLabel: 'Docker Sandbox Executed' },
    { key: 'ANALYZING_ROOT_CAUSE', label: 'Root Cause', fullLabel: 'Root Cause Identified' },
    { key: 'GENERATING_PATCH', label: 'Patching', fullLabel: 'Structured Patch Applied' },
    { key: 'VERIFYING_FIX', label: 'Verify', fullLabel: 'Regression Tests Verified' },
    { key: 'COMPLETED', label: 'Complete', fullLabel: 'Investigation Complete' },
  ];

  const getStageIndex = (stageKey) => {
    if (!stageKey) return -1;
    if (stageKey === 'COMPLETED') return stages.length;
    return stages.findIndex((s) => s.key === stageKey);
  };

  const currentIdx = getStageIndex(currentStage);

  return (
    <div className="w-full glass-panel p-5 rounded-2xl border border-surface-border space-y-4">
      <div className="flex items-center justify-between">
        <div className="flex items-center space-x-2">
          <Cpu className="w-4 h-4 text-brand" />
          <h3 className="text-sm font-bold text-txt-primary">AI Debugging Pipeline Execution</h3>
        </div>
        <span className="text-xs font-mono text-txt-muted">
          {currentIdx >= stages.length ? '10 / 10 Stages Complete' : `${Math.max(0, currentIdx + 1)} / 10 Stages`}
        </span>
      </div>

      {/* Progress Bar */}
      <div className="w-full h-2 bg-surface-bg rounded-full overflow-hidden border border-surface-border">
        <div
          className={`h-full transition-all duration-500 rounded-full ${
            isFailed
              ? 'bg-status-error'
              : currentIdx >= stages.length
              ? 'bg-status-success'
              : 'bg-gradient-to-r from-brand-muted via-brand to-brand-hover'
          }`}
          style={{
            width: `${isFailed ? 100 : Math.min(100, Math.max(5, ((currentIdx + 1) / stages.length) * 100))}%`,
          }}
        />
      </div>

      {/* Stage Chips Stepper */}
      <div className="grid grid-cols-2 sm:grid-cols-5 md:grid-cols-10 gap-2 pt-2">
        {stages.map((stage, idx) => {
          const isCompleted = currentIdx > idx || currentStage === 'COMPLETED';
          const isCurrent = currentIdx === idx && currentStage !== 'COMPLETED';

          let stateStyle = 'bg-surface-bg text-txt-muted border-surface-border';
          if (isCompleted) {
            stateStyle = 'bg-status-successBg text-status-success border-status-successBorder font-medium';
          } else if (isCurrent) {
            stateStyle = 'bg-brand/10 text-brand border-brand/40 font-bold stage-pulsing shadow-brand-glow';
          } else if (isFailed && isCurrent) {
            stateStyle = 'bg-status-errorBg text-status-error border-status-errorBorder font-bold';
          }

          return (
            <div
              key={stage.key}
              className={`p-2 rounded-xl border text-[11px] flex flex-col items-center justify-center text-center transition ${stateStyle}`}
              title={stage.fullLabel}
            >
              <div className="mb-1">
                {isCompleted ? (
                  <CheckCircle2 className="w-3.5 h-3.5" />
                ) : isCurrent ? (
                  <span className="w-2.5 h-2.5 rounded-full bg-brand animate-ping inline-block"></span>
                ) : (
                  <Clock className="w-3.5 h-3.5 opacity-40" />
                )}
              </div>
              <span className="truncate w-full leading-tight font-mono text-[10px]">{stage.label}</span>
            </div>
          );
        })}
      </div>
    </div>
  );
}
