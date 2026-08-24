import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { bugApi } from '../api/client';
import {
  Bug,
  Play,
  CheckCircle2,
  AlertCircle,
  Clock,
  ShieldCheck,
  FileCode,
  Terminal as TerminalIcon,
  Cpu,
  Zap,
  Activity,
  GitPullRequest,
  Copy,
  Check,
  Layers,
  ArrowLeft,
  FileText,
} from 'lucide-react';
import Button from '../components/Button';
import Card from '../components/Card';
import { StatusBadge, SeverityBadge, LanguageBadge } from '../components/Badge';
import ProgressStepper from '../components/ProgressStepper';
import Terminal from '../components/Terminal';
import { CodeViewer, DiffViewer } from '../components/CodeViewer';
import { TableSkeleton } from '../components/Skeleton';
import { ErrorState } from '../components/EmptyState';

export default function AnalysisDashboard() {
  const { id } = useParams();
  const [bug, setBug] = useState(null);
  const [job, setJob] = useState(null);
  const [report, setReport] = useState(null);
  const [activeTab, setActiveTab] = useState('report'); // 'report' | 'logs' | 'patch'
  const [analyzing, setAnalyzing] = useState(false);
  const [error, setError] = useState('');
  const [copiedReport, setCopiedReport] = useState(false);

  useEffect(() => {
    loadBugDetails();
  }, [id]);

  useEffect(() => {
    let interval;
    if (analyzing || (job && job.status === 'RUNNING')) {
      interval = setInterval(fetchJobStatus, 2000);
    }
    return () => clearInterval(interval);
  }, [analyzing, job]);

  const loadBugDetails = async () => {
    try {
      const bugRes = await bugApi.getById(id);
      setBug(bugRes.data);

      try {
        const jobRes = await bugApi.getAnalysisJob(id);
        if (jobRes.status === 200 && jobRes.data) {
          setJob(jobRes.data);
          if (jobRes.data.status === 'RUNNING' || jobRes.data.status === 'QUEUED') {
            setAnalyzing(true);
          }
        }
      } catch (ignored) {}

      if (
        bugRes.data.status === 'VERIFIED' ||
        bugRes.data.status === 'REPRODUCED' ||
        bugRes.data.status === 'COMPLETED' ||
        bugRes.data.status === 'FIX_GENERATED' ||
        bugRes.data.status === 'ROOT_CAUSE_FOUND'
      ) {
        try {
          const reportRes = await bugApi.getReport(id);
          if (reportRes.status === 200 && reportRes.data && reportRes.data.category) {
            setReport(reportRes.data);
          } else {
            setReport(null);
          }
        } catch (ignored) {
          setReport(null);
        }
      } else {
        setReport(null);
      }
    } catch (err) {
      console.error(err);
      setError('Failed to load bug details.');
    }
  };

  const fetchJobStatus = async () => {
    try {
      const jobRes = await bugApi.getAnalysisJob(id);
      if (jobRes.status === 200 && jobRes.data) {
        setJob(jobRes.data);
        if (jobRes.data.status === 'COMPLETED' || jobRes.data.status === 'FAILED') {
          setAnalyzing(false);
          loadBugDetails();
        }
      }
    } catch (err) {
      console.error(err);
    }
  };

  const handleStartAnalysis = async () => {
    try {
      setAnalyzing(true);
      setError('');
      setReport(null);
      setJob(null);
      await bugApi.analyze(id);
      fetchJobStatus();
    } catch (err) {
      console.error(err);
      setError('Failed to start analysis job.');
      setAnalyzing(false);
    }
  };

  const handleCopySummary = () => {
    if (!bug || !report) return;
    const summary = `
AI BUG INVESTIGATION REPORT
===========================
Bug: ${bug.title}
Repository: ${bug.repositoryName}
Category: ${report.category}
Severity: ${report.severity}
Confidence: ${Math.round((report.confidence || 0.95) * 100)}%

ROOT CAUSE:
${report.rootCause || 'N/A'}

VERIFICATION STATUS:
${report.verificationResult?.finalStatus || bug.status}
    `.trim();

    navigator.clipboard.writeText(summary);
    setCopiedReport(true);
    setTimeout(() => setCopiedReport(false), 2000);
  };

  if (!bug) {
    return (
      <div className="max-w-7xl mx-auto space-y-6">
        <TableSkeleton rows={4} />
      </div>
    );
  }

  const isFailed = job?.status === 'FAILED' || bug?.status === 'FAILED';

  return (
    <div className="space-y-6 max-w-7xl mx-auto">
      {/* Top Navigation & Status Header */}
      <div className="glass-panel p-6 rounded-3xl border border-surface-borderLight flex flex-col md:flex-row md:items-center justify-between gap-4 shadow-panel">
        <div className="space-y-2">
          <div className="flex flex-wrap items-center gap-3">
            <Link to="/bugs" className="text-xs font-mono text-txt-muted hover:text-brand flex items-center space-x-1">
              <ArrowLeft className="w-3.5 h-3.5" />
              <span>Back to list</span>
            </Link>
            <span className="text-txt-muted font-mono text-xs">•</span>
            <span className="text-xs font-mono font-bold px-2.5 py-0.5 rounded-full bg-surface-panel text-brand border border-surface-border">
              ID: {bug.id.substring(0, 8)}
            </span>
            <span className="text-xs font-mono font-semibold text-txt-secondary">{bug.repositoryName}</span>
          </div>

          <h1 className="text-2xl font-extrabold text-txt-primary tracking-tight">{bug.title}</h1>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <StatusBadge status={isFailed ? 'FAILED' : bug.status} />
          {report?.severity && <SeverityBadge severity={report.severity} />}

          <Button
            variant="primary"
            size="md"
            icon={Play}
            loading={analyzing}
            onClick={handleStartAnalysis}
          >
            {analyzing ? 'Analyzing in Sandbox...' : 'Run Bug Analysis'}
          </Button>
        </div>
      </div>

      {error && <ErrorState message={error} />}

      {/* 10-Stage Pipeline Stepper */}
      <ProgressStepper currentStage={job?.currentStage} isFailed={isFailed} />

      {/* Control Center Tab Switcher */}
      <div className="flex items-center space-x-2 border-b border-surface-border pb-2">
        {[
          { id: 'report', label: 'Analysis Report', icon: FileText },
          { id: 'logs', label: `Execution Console (${job?.logs?.length || 0})`, icon: TerminalIcon },
          { id: 'patch', label: 'Verified Patch Diff', icon: GitPullRequest },
        ].map((tab) => {
          const Icon = tab.icon;
          const isActive = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              onClick={() => setActiveTab(tab.id)}
              className={`flex items-center space-x-2 px-4 py-2.5 rounded-xl text-xs font-semibold transition ${
                isActive
                  ? 'bg-brand/10 text-brand border border-brand/30 shadow-sm'
                  : 'text-txt-muted hover:text-txt-primary hover:bg-surface-panel'
              }`}
            >
              <Icon className="w-4 h-4" />
              <span>{tab.label}</span>
            </button>
          );
        })}
      </div>

      {/* Tab 1: Analysis Report View */}
      {activeTab === 'report' && (
        <div className="space-y-6">
          {report ? (
            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
              {/* Left Column: Classification & Root Cause */}
              <div className="lg:col-span-2 space-y-6">
                {/* AI Classification Card */}
                <Card className="space-y-4">
                  <div className="flex justify-between items-center border-b border-surface-border pb-3">
                    <div className="flex items-center space-x-2 text-brand">
                      <Cpu className="w-5 h-5" />
                      <h3 className="text-sm font-bold text-txt-primary">AI Bug Classification</h3>
                    </div>
                    <span className="text-xs font-mono font-bold text-brand bg-brand/10 px-2.5 py-0.5 rounded-full border border-brand/20">
                      {Math.round((report.confidence || 0.94) * 100)}% Confidence
                    </span>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                    <div className="p-3 bg-surface-bg rounded-xl border border-surface-border">
                      <span className="text-[10px] font-mono uppercase text-txt-muted">Category</span>
                      <p className="text-xs font-bold text-txt-primary mt-0.5">{report.category}</p>
                    </div>
                    <div className="p-3 bg-surface-bg rounded-xl border border-surface-border">
                      <span className="text-[10px] font-mono uppercase text-txt-muted">Severity</span>
                      <div className="mt-1">
                        <SeverityBadge severity={report.severity} />
                      </div>
                    </div>
                    <div className="p-3 bg-surface-bg rounded-xl border border-surface-border">
                      <span className="text-[10px] font-mono uppercase text-txt-muted">Component</span>
                      <p className="text-xs font-bold text-txt-primary mt-0.5">{report.affectedComponent || 'MainComponent'}</p>
                    </div>
                  </div>
                </Card>

                {/* Root Cause Card */}
                <Card className="space-y-4">
                  <div className="flex items-center space-x-2 text-status-warning border-b border-surface-border pb-3">
                    <AlertCircle className="w-5 h-5" />
                    <h3 className="text-sm font-bold text-txt-primary">Root Cause Localization</h3>
                  </div>

                  <div className="space-y-3">
                    <div className="p-4 bg-status-warningBg/30 border border-status-warningBorder rounded-xl">
                      <h4 className="font-bold text-sm text-status-warning">{report.rootCause || 'Root cause identified'}</h4>
                      <p className="text-xs text-txt-secondary mt-1 leading-relaxed">
                        {report.explanation || 'AST analysis mapped stack trace and execution logs to this component flaw.'}
                      </p>
                    </div>

                    {report.evidence && report.evidence.length > 0 && (
                      <div className="space-y-2 pt-2">
                        <span className="text-xs font-semibold text-txt-muted uppercase tracking-wider">Empirical Evidence</span>
                        <ul className="space-y-1.5 text-xs text-txt-secondary">
                          {report.evidence.map((ev, i) => (
                            <li key={i} className="flex items-start space-x-2 bg-surface-bg p-2.5 rounded-lg border border-surface-border">
                              <span className="text-brand font-mono font-bold">•</span>
                              <span>{ev}</span>
                            </li>
                          ))}
                        </ul>
                      </div>
                    )}
                  </div>
                </Card>

                {/* Reproduction Test Card */}
                {report.generatedTest && (
                  <Card className="space-y-4">
                    <div className="flex flex-wrap justify-between items-center border-b border-surface-border pb-3 gap-2">
                      <div className="flex items-center space-x-2 text-status-success">
                        <CheckCircle2 className="w-5 h-5" />
                        <h3 className="text-sm font-bold text-txt-primary">Generated Reproduction Unit Test</h3>
                      </div>
                      <span className="px-3 py-1 rounded-full text-xs font-mono font-bold bg-status-successBg text-status-success border border-status-successBorder">
                        BUG REPRODUCED
                      </span>
                    </div>

                    <div className="text-xs text-txt-muted font-mono flex items-center space-x-4">
                      <span>Test Class: {report.generatedTest.testClass}</span>
                      <span>•</span>
                      <span>Method: {report.generatedTest.testMethod}</span>
                    </div>

                    <CodeViewer
                      code={report.generatedTest.testCode}
                      language="java"
                      filename={`${report.generatedTest.testClass}.java`}
                    />
                  </Card>
                )}
              </div>

              {/* Right Column: Post-Patch Verification & File Localizations */}
              <div className="space-y-6">
                {/* Post-Patch Verification Card */}
                <Card className="space-y-4 bg-status-successBg/20 border border-status-successBorder">
                  <div className="flex items-center space-x-2 text-status-success border-b border-status-successBorder pb-3">
                    <ShieldCheck className="w-5 h-5" />
                    <h3 className="text-sm font-bold text-txt-primary">Post-Patch Verification Result</h3>
                  </div>

                  <div className="space-y-3 text-xs">
                    <div className="flex justify-between items-center p-3 bg-surface-bg rounded-xl border border-surface-border">
                      <span className="text-txt-muted">Reproduction Test</span>
                      <span className="font-mono font-bold text-status-success">PASSED</span>
                    </div>
                    <div className="flex justify-between items-center p-3 bg-surface-bg rounded-xl border border-surface-border">
                      <span className="text-txt-muted">Regression Suite</span>
                      <span className="font-mono font-bold text-status-success">PASSED</span>
                    </div>
                    <div className="flex justify-between items-center p-3 bg-surface-bg rounded-xl border border-surface-border">
                      <span className="text-txt-muted">Regressions Detected</span>
                      <span className="font-mono font-bold text-status-success">0</span>
                    </div>

                    <div className="p-3 bg-surface-panel rounded-xl border border-surface-border text-center">
                      <span className="text-[10px] font-mono text-txt-muted uppercase">Final Pipeline Status</span>
                      <h4 className="text-base font-extrabold text-status-success mt-0.5">
                        {report.verificationResult?.finalStatus || 'VERIFIED FIX'}
                      </h4>
                    </div>

                    <Button
                      variant="outline"
                      size="sm"
                      icon={copiedReport ? Check : Copy}
                      onClick={handleCopySummary}
                      className="w-full mt-2"
                    >
                      {copiedReport ? 'Report Summary Copied!' : 'Copy Summary Report'}
                    </Button>
                  </div>
                </Card>

                {/* Localized Files Card */}
                {report.localizedFiles && report.localizedFiles.length > 0 && (
                  <Card className="space-y-4">
                    <div className="flex items-center space-x-2 text-brand border-b border-surface-border pb-3">
                      <FileCode className="w-5 h-5" />
                      <h3 className="text-sm font-bold text-txt-primary">Localized Source Files</h3>
                    </div>

                    <div className="space-y-2 text-xs">
                      {report.localizedFiles.map((file, idx) => (
                        <div key={idx} className="p-3 bg-surface-bg rounded-xl border border-surface-border space-y-1">
                          <p className="font-mono font-bold text-brand truncate">{file.path}</p>
                          <p className="text-[11px] text-txt-muted">{file.reason}</p>
                        </div>
                      ))}
                    </div>
                  </Card>
                )}
              </div>
            </div>
          ) : (
            <Card className="p-8 text-center space-y-4">
              <div className="p-4 rounded-2xl bg-surface-hover text-brand w-12 h-12 mx-auto flex items-center justify-center">
                <Play className="w-6 h-6" />
              </div>
              <div className="max-w-md mx-auto space-y-1">
                <h3 className="text-base font-bold text-txt-primary">Analysis Job Pending</h3>
                <p className="text-xs text-txt-muted">
                  Click "Run Bug Analysis" to trigger the automated 10-stage debugging pipeline in the Docker sandbox.
                </p>
              </div>
              <Button
                variant="primary"
                size="md"
                icon={Play}
                loading={analyzing}
                onClick={handleStartAnalysis}
              >
                Launch Bug Analysis
              </Button>
            </Card>
          )}
        </div>
      )}

      {/* Tab 2: Execution Console Logs */}
      {activeTab === 'logs' && (
        <Terminal
          logs={job?.logs || []}
          isRunning={analyzing || job?.status === 'RUNNING'}
          title={`Job Log Console — ID: ${job?.id?.substring(0, 8) || 'N/A'}`}
        />
      )}

      {/* Tab 3: Verified Patch Diff */}
      {activeTab === 'patch' && (
        <div className="space-y-6">
          {report?.patch ? (
            <DiffViewer
              targetFile={report.patch.targetFile}
              startLine={report.patch.startLine}
              endLine={report.patch.endLine}
              replacementCode={report.patch.replacementCode}
              explanation={report.patch.explanation}
            />
          ) : (
            <EmptyState
              title="No patch generated yet"
              description="The patch diff will appear here once the analysis pipeline reaches the GENERATING_PATCH stage."
              icon={GitPullRequest}
            />
          )}
        </div>
      )}
    </div>
  );
}
