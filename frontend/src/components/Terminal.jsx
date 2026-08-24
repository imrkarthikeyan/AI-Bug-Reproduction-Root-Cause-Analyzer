import React, { useRef, useEffect, useState } from 'react';
import { Terminal as TerminalIcon, Copy, Check, Trash2, ArrowDown } from 'lucide-react';

export default function Terminal({ logs = [], title = 'Execution Log Console', isRunning = false }) {
  const [copied, setCopied] = useState(false);
  const [autoScroll, setAutoScroll] = useState(true);
  const consoleEndRef = useRef(null);

  useEffect(() => {
    if (autoScroll && consoleEndRef.current) {
      consoleEndRef.current.scrollIntoView({ behavior: 'smooth' });
    }
  }, [logs, autoScroll]);

  const handleCopy = () => {
    const fullLogs = logs.join('\n');
    navigator.clipboard.writeText(fullLogs);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <div className="rounded-2xl bg-[#0d0d0c] border border-surface-border overflow-hidden flex flex-col font-mono text-xs shadow-2xl">
      {/* Terminal Header Bar */}
      <div className="bg-[#171715] px-4 py-2.5 border-b border-surface-border flex items-center justify-between">
        <div className="flex items-center space-x-2">
          <div className="flex space-x-1.5">
            <span className="w-2.5 h-2.5 rounded-full bg-red-500/80 inline-block"></span>
            <span className="w-2.5 h-2.5 rounded-full bg-yellow-500/80 inline-block"></span>
            <span className="w-2.5 h-2.5 rounded-full bg-green-500/80 inline-block"></span>
          </div>
          <div className="flex items-center space-x-2 text-txt-muted text-xs pl-2">
            <TerminalIcon className="w-3.5 h-3.5 text-brand" />
            <span className="font-semibold text-txt-secondary">{title}</span>
            {isRunning && (
              <span className="inline-flex items-center space-x-1 px-2 py-0.5 rounded-full bg-brand/10 text-brand border border-brand/20 text-[10px]">
                <span className="w-1.5 h-1.5 rounded-full bg-brand animate-ping"></span>
                <span>EXECUTION IN PROGRESS</span>
              </span>
            )}
          </div>
        </div>

        <div className="flex items-center space-x-2">
          <button
            onClick={() => setAutoScroll(!autoScroll)}
            className={`px-2 py-1 rounded text-[11px] transition ${
              autoScroll ? 'bg-surface-panel text-brand border border-brand/20' : 'text-txt-muted hover:text-txt-primary'
            }`}
            title="Toggle Auto Scroll"
          >
            <ArrowDown className="w-3 h-3 inline mr-1" />
            Auto-scroll
          </button>
          <button
            onClick={handleCopy}
            className="p-1 rounded text-txt-muted hover:text-txt-primary hover:bg-surface-panel transition"
            title="Copy Logs"
          >
            {copied ? <Check className="w-3.5 h-3.5 text-status-success" /> : <Copy className="w-3.5 h-3.5" />}
          </button>
        </div>
      </div>

      {/* Console Output Body */}
      <div className="p-4 overflow-y-auto max-h-80 space-y-1 bg-[#0d0d0c] text-txt-primary leading-relaxed">
        {logs.length === 0 ? (
          <div className="text-txt-muted italic">Waiting for execution logs...</div>
        ) : (
          logs.map((log, index) => {
            const isSuccess = log.includes('✓') || log.includes('SUCCESS') || log.includes('PASSED');
            const isError = log.includes('✖') || log.includes('FAILED') || log.includes('Error');
            const isWarning = log.includes('⚠') || log.includes('WARN');

            let textColor = 'text-txt-secondary';
            if (isSuccess) textColor = 'text-status-success';
            if (isError) textColor = 'text-status-error font-semibold';
            if (isWarning) textColor = 'text-status-warning';

            return (
              <div key={index} className={`whitespace-pre-wrap break-all ${textColor}`}>
                <span className="text-txt-muted opacity-50 mr-2 select-none">
                  [{String(index + 1).padStart(2, '0')}]
                </span>
                {log}
              </div>
            );
          })
        )}
        <div ref={consoleEndRef} />
      </div>
    </div>
  );
}
