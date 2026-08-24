import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { bugApi, repoApi } from '../api/client';
import {
  Bug,
  GitBranch,
  ShieldCheck,
  Zap,
  ArrowRight,
  Activity,
  Plus,
  Cpu,
  CheckCircle2,
  AlertCircle,
  Clock,
  Layers,
  FileCode,
} from 'lucide-react';
import Button from '../components/Button';
import Card from '../components/Card';
import { StatusBadge, SeverityBadge, LanguageBadge } from '../components/Badge';
import { TableSkeleton } from '../components/Skeleton';
import { EmptyState } from '../components/EmptyState';

export default function Dashboard() {
  const [repositories, setRepositories] = useState([]);
  const [bugs, setBugs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [demoLoading, setDemoLoading] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    loadData();
  }, []);

  const loadData = async () => {
    try {
      const [repoRes, bugRes] = await Promise.all([repoApi.list(), bugApi.list()]);
      setRepositories(repoRes.data);
      setBugs(bugRes.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const handleRunDemo = async () => {
    try {
      setDemoLoading(true);
      const res = await bugApi.createDemoTransferBug();
      navigate(`/bugs/${res.data.id}/analysis`);
    } catch (err) {
      console.error(err);
    } finally {
      setDemoLoading(false);
    }
  };

  const totalBugs = bugs.length;
  const verifiedCount = bugs.filter((b) => b.status === 'VERIFIED').length;
  const inProgressCount = bugs.filter((b) => ['QUEUED', 'ANALYZING', 'CODE_LOCALIZED', 'TEST_GENERATED', 'TESTING', 'REPRODUCED', 'ROOT_CAUSE_FOUND', 'FIX_GENERATED', 'VERIFYING'].includes(b.status)).length;
  const failedCount = bugs.filter((b) => b.status === 'FAILED' || b.status === 'REGRESSION_DETECTED').length;
  const completedCount = bugs.filter((b) => ['COMPLETED', 'VERIFIED'].includes(b.status)).length;

  return (
    <div className="space-y-8 max-w-7xl mx-auto">
      {/* Hero Overview Banner */}
      <div className="relative overflow-hidden glass-panel p-8 rounded-3xl border border-surface-borderLight bg-gradient-to-r from-surface-panel via-surface-card to-surface-bg shadow-panel">
        <div className="relative z-10 max-w-3xl space-y-4">
          <div className="inline-flex items-center space-x-2 px-3 py-1 rounded-full bg-brand/10 text-brand border border-brand/30 text-xs font-semibold uppercase tracking-wider">
            <Zap className="w-3.5 h-3.5" />
            <span>Autonomous Debugging Sandbox</span>
          </div>

          <h1 className="text-3xl sm:text-4xl font-extrabold text-txt-primary tracking-tight leading-tight">
            AI Bug Reproduction & Root Cause Analyzer
          </h1>

          <p className="text-sm text-txt-secondary leading-relaxed">
            Investigate software bugs automatically using AI-powered AST code analysis, reproduction test generation, and isolated Docker container verification.
          </p>

          <div className="pt-2 flex flex-wrap gap-4 items-center">
            <Button
              variant="primary"
              size="md"
              icon={Plus}
              onClick={() => navigate('/bugs/new')}
            >
              New Investigation
            </Button>

            <Button
              variant="secondary"
              size="md"
              icon={Zap}
              loading={demoLoading}
              onClick={handleRunDemo}
            >
              Demonstrate Transfer Service Bug
            </Button>
          </div>
        </div>
      </div>

      {/* Metrics Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <Card className="p-5 flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-txt-muted uppercase tracking-wider">Total</p>
            <h3 className="text-2xl font-extrabold text-txt-primary mt-1">{totalBugs}</h3>
          </div>
          <div className="p-3 rounded-xl bg-surface-hover text-txt-secondary border border-surface-border">
            <Bug className="w-5 h-5" />
          </div>
        </Card>

        <Card className="p-5 flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-txt-muted uppercase tracking-wider">In Progress</p>
            <h3 className="text-2xl font-extrabold text-status-info mt-1">{inProgressCount}</h3>
          </div>
          <div className="p-3 rounded-xl bg-status-infoBg text-status-info border border-status-infoBorder">
            <Activity className="w-5 h-5" />
          </div>
        </Card>

        <Card className="p-5 flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-txt-muted uppercase tracking-wider">Completed</p>
            <h3 className="text-2xl font-extrabold text-txt-primary mt-1">{completedCount}</h3>
          </div>
          <div className="p-3 rounded-xl bg-surface-hover text-brand border border-surface-border">
            <CheckCircle2 className="w-5 h-5" />
          </div>
        </Card>

        <Card className="p-5 flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-txt-muted uppercase tracking-wider">Verified Fixes</p>
            <h3 className="text-2xl font-extrabold text-status-success mt-1">{verifiedCount}</h3>
          </div>
          <div className="p-3 rounded-xl bg-status-successBg text-status-success border border-status-successBorder">
            <ShieldCheck className="w-5 h-5" />
          </div>
        </Card>

        <Card className="p-5 flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-txt-muted uppercase tracking-wider">Failed</p>
            <h3 className="text-2xl font-extrabold text-status-error mt-1">{failedCount}</h3>
          </div>
          <div className="p-3 rounded-xl bg-status-errorBg text-status-error border border-status-errorBorder">
            <AlertCircle className="w-5 h-5" />
          </div>
        </Card>
      </div>

      {/* How it works Breakdown for New Users */}
      <Card className="p-6 space-y-4">
        <div className="flex items-center space-x-2 border-b border-surface-border pb-3">
          <Layers className="w-5 h-5 text-brand" />
          <h2 className="text-base font-bold text-txt-primary">How the Autonomous Debugger Works</h2>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-6 gap-3 pt-1">
          {[
            { step: '01', title: 'Clone Repo', desc: 'JGit clones workspace' },
            { step: '02', title: 'Detect Profile', desc: 'Identifies language & build' },
            { step: '03', title: 'AST Analysis', desc: 'Extracts classes & methods' },
            { step: '04', title: 'Repro Test', desc: 'Gemini writes unit test' },
            { step: '05', title: 'Sandbox Execution', desc: 'Runs in Docker container' },
            { step: '06', title: 'Patch & Verify', desc: 'Verifies zero regressions' },
          ].map((item) => (
            <div key={item.step} className="p-3 rounded-xl bg-surface-bg border border-surface-border space-y-1 text-left">
              <span className="text-[10px] font-mono font-bold text-brand">{item.step}</span>
              <h4 className="text-xs font-bold text-txt-primary">{item.title}</h4>
              <p className="text-[11px] text-txt-muted leading-tight">{item.desc}</p>
            </div>
          ))}
        </div>
      </Card>

      {/* Recent Investigations List */}
      <Card className="p-6 space-y-4">
        <div className="flex justify-between items-center border-b border-surface-border pb-4">
          <div className="flex items-center space-x-2">
            <Activity className="w-5 h-5 text-brand" />
            <h2 className="text-base font-bold text-txt-primary">Recent AI Investigations</h2>
          </div>
          <Link to="/bugs" className="text-xs font-semibold text-brand hover:underline flex items-center space-x-1">
            <span>View all investigations</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>

        {loading ? (
          <TableSkeleton rows={4} />
        ) : bugs.length === 0 ? (
          <EmptyState
            title="No bug investigations yet"
            description="Start your first AI bug investigation or click Demonstrate Transfer Service Bug."
            actionLabel="Start Investigation"
            onAction={() => navigate('/bugs/new')}
          />
        ) : (
          <div className="divide-y divide-surface-border/60">
            {bugs.slice(0, 5).map((bug) => (
              <div
                key={bug.id}
                onClick={() => navigate(`/bugs/${bug.id}/analysis`)}
                className="py-4 px-2 hover:bg-surface-hover/60 rounded-xl cursor-pointer transition flex flex-col sm:flex-row sm:items-center justify-between gap-4 group"
              >
                <div className="space-y-1.5 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <h4 className="font-bold text-sm text-txt-primary group-hover:text-brand transition">
                      {bug.title}
                    </h4>
                    <StatusBadge status={bug.status} />
                  </div>
                  <div className="flex flex-wrap items-center gap-3 text-xs text-txt-muted font-mono">
                    <span>Repo: {bug.repositoryName}</span>
                    <span>•</span>
                    <span>Env: {bug.environment || 'Java 21'}</span>
                    <span>•</span>
                    <span>{new Date(bug.createdAt).toLocaleDateString()}</span>
                  </div>
                </div>

                <div className="flex items-center space-x-3 shrink-0">
                  <ArrowRight className="w-4 h-4 text-txt-muted group-hover:text-brand group-hover:translate-x-1 transition" />
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
