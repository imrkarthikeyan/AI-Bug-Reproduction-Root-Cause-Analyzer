import React, { useState } from 'react';
import { Copy, Check, FileCode, GitPullRequest } from 'lucide-react';

export function CodeViewer({ code, language = 'java', filename, title }) {
  const [copied, setCopied] = useState(false);

  const handleCopy = () => {
    navigator.clipboard.writeText(code);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const lines = code ? code.split('\n') : [];

  return (
    <div className="rounded-2xl bg-[#0e0e0d] border border-surface-border overflow-hidden font-mono text-xs shadow-xl">
      {/* Header */}
      <div className="bg-[#171715] px-4 py-2 border-b border-surface-border flex items-center justify-between">
        <div className="flex items-center space-x-2 text-txt-secondary">
          <FileCode className="w-4 h-4 text-brand" />
          <span className="font-semibold text-txt-primary">{filename || title || 'Source Code'}</span>
          {language && (
            <span className="px-2 py-0.5 rounded bg-surface-panel text-[10px] text-txt-muted uppercase font-bold">
              {language}
            </span>
          )}
        </div>

        <button
          onClick={handleCopy}
          className="p-1 rounded text-txt-muted hover:text-txt-primary hover:bg-surface-panel transition flex items-center space-x-1"
        >
          {copied ? (
            <>
              <Check className="w-3.5 h-3.5 text-status-success" />
              <span className="text-[10px] text-status-success">Copied!</span>
            </>
          ) : (
            <>
              <Copy className="w-3.5 h-3.5" />
              <span className="text-[10px]">Copy</span>
            </>
          )}
        </button>
      </div>

      {/* Code Body */}
      <div className="p-4 overflow-x-auto max-h-96 text-txt-primary leading-relaxed">
        <table className="w-full border-collapse">
          <tbody>
            {lines.map((line, idx) => (
              <tr key={idx} className="hover:bg-surface-hover/50">
                <td className="w-10 text-right pr-4 text-txt-muted opacity-40 select-none font-mono text-[11px]">
                  {idx + 1}
                </td>
                <td className="whitespace-pre font-mono text-xs">{line}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function DiffViewer({ targetFile, startLine, endLine, replacementCode, explanation }) {
  const [copied, setCopied] = useState(false);

  const handleCopy = () => {
    navigator.clipboard.writeText(replacementCode);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const lines = replacementCode ? replacementCode.split('\n') : [];

  return (
    <div className="rounded-2xl bg-[#0e0e0d] border border-surface-border overflow-hidden font-mono text-xs shadow-2xl">
      {/* Header */}
      <div className="bg-[#171715] px-4 py-3 border-b border-surface-border flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center space-x-2 text-txt-primary">
          <GitPullRequest className="w-4 h-4 text-status-success" />
          <span className="font-bold text-sm text-brand">{targetFile || 'Target Patch File'}</span>
          {startLine && endLine && (
            <span className="px-2 py-0.5 rounded bg-surface-panel text-txt-muted text-[11px] font-semibold border border-surface-border">
              Lines {startLine} - {endLine}
            </span>
          )}
        </div>

        <button
          onClick={handleCopy}
          className="px-3 py-1 rounded-lg bg-surface-panel border border-surface-border text-txt-secondary hover:text-txt-primary transition text-xs flex items-center space-x-1.5"
        >
          {copied ? <Check className="w-3.5 h-3.5 text-status-success" /> : <Copy className="w-3.5 h-3.5" />}
          <span>{copied ? 'Copied' : 'Copy Patch Code'}</span>
        </button>
      </div>

      {explanation && (
        <div className="px-4 py-2.5 bg-surface-panel/60 border-b border-surface-border text-txt-secondary font-sans text-xs">
          <strong className="text-brand font-semibold">Patch Explanation:</strong> {explanation}
        </div>
      )}

      {/* Diff Code Display */}
      <div className="p-4 overflow-x-auto max-h-96">
        <table className="w-full border-collapse font-mono text-xs">
          <tbody>
            {lines.map((line, idx) => {
              const isAddition = line.trim().startsWith('+') || line.trim().startsWith('accountRepository.save') || line.trim().startsWith('save');
              const lineBg = isAddition ? 'bg-status-successBg/60 text-status-success font-semibold' : 'hover:bg-surface-hover/50 text-txt-primary';
              const prefix = isAddition ? '+' : ' ';

              return (
                <tr key={idx} className={lineBg}>
                  <td className="w-8 text-right pr-3 text-txt-muted opacity-40 select-none font-mono text-[11px]">
                    {startLine ? startLine + idx : idx + 1}
                  </td>
                  <td className="w-6 text-center select-none font-bold text-status-success">
                    {prefix}
                  </td>
                  <td className="whitespace-pre font-mono text-xs py-0.5">{line}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}
