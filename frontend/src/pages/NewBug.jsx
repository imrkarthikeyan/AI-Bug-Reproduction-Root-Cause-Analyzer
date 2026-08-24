import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { bugApi, repoApi } from '../api/client';
import { Bug, Zap, ArrowRight, Layers, RotateCcw, Cpu } from 'lucide-react';
import Button from '../components/Button';
import Card from '../components/Card';
import { Input, Textarea, Select } from '../components/Input';
import { ErrorState } from '../components/EmptyState';

export default function NewBug() {
  const [repositories, setRepositories] = useState([]);
  const [repositoryId, setRepositoryId] = useState('');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [expectedBehavior, setExpectedBehavior] = useState('');
  const [actualBehavior, setActualBehavior] = useState('');
  const [stackTrace, setStackTrace] = useState('');
  const [environment, setEnvironment] = useState('Java 21 / Spring Boot 3');
  const [loading, setLoading] = useState(false);
  const [demoLoading, setDemoLoading] = useState(false);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  useEffect(() => {
    loadRepos();
  }, []);

  const loadRepos = async () => {
    try {
      const res = await repoApi.list();
      setRepositories(res.data);
      if (res.data.length > 0) {
        setRepositoryId(res.data[0].id);
      }
    } catch (err) {
      console.error(err);
    }
  };

  const handlePrefillDemo = async () => {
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

  const handleClear = () => {
    setTitle('');
    setDescription('');
    setExpectedBehavior('');
    setActualBehavior('');
    setStackTrace('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!repositoryId) {
      setError('Please select a target repository before submitting.');
      return;
    }

    try {
      setLoading(true);
      const res = await bugApi.create({
        repositoryId,
        title,
        description,
        expectedBehavior,
        actualBehavior,
        stackTrace,
        environment,
      });
      navigate(`/bugs/${res.data.id}/analysis`);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to submit bug report.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-6xl mx-auto space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row justify-between sm:items-center gap-4 border-b border-surface-border pb-4">
        <div>
          <h1 className="text-2xl font-bold text-txt-primary flex items-center space-x-2">
            <Bug className="w-6 h-6 text-brand" />
            <span>Start a New Bug Investigation</span>
          </h1>
          <p className="text-xs text-txt-muted mt-1">
            Give the AI a repository and problem details. The analyzer will reproduce the bug, identify its root cause, generate a fix, & verify the result.
          </p>
        </div>

        <Button
          variant="secondary"
          size="sm"
          icon={Zap}
          loading={demoLoading}
          onClick={handlePrefillDemo}
        >
          Pre-fill & Run Demo Transfer Bug
        </Button>
      </div>

      {error && <ErrorState message={error} />}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Form Panel */}
        <Card className="lg:col-span-2 space-y-5">
          <form onSubmit={handleSubmit} className="space-y-5">
            <Select
              label="Target Repository"
              required
              value={repositoryId}
              onChange={(e) => setRepositoryId(e.target.value)}
            >
              {repositories.length === 0 ? (
                <option value="">No repositories available - Load Demo Repo first</option>
              ) : (
                repositories.map((repo) => (
                  <option key={repo.id} value={repo.id}>
                    {repo.name} ({repo.url}) [{repo.branch}]
                  </option>
                ))
              )}
            </Select>

            <Input
              label="Bug Title"
              type="text"
              required
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g. Transfer service does not reduce sender balance"
            />

            <Textarea
              label="Problem Description"
              rows={3}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Detailed explanation of the issue, steps to reproduce, or symptom observations..."
            />

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Textarea
                label="Expected Behavior"
                rows={3}
                value={expectedBehavior}
                onChange={(e) => setExpectedBehavior(e.target.value)}
                placeholder="Sender balance should be reduced from 10,000 to 5,000 after transfer..."
              />
              <Textarea
                label="Actual Behavior"
                rows={3}
                value={actualBehavior}
                onChange={(e) => setActualBehavior(e.target.value)}
                placeholder="Sender balance remains 10,000 after transfer..."
              />
            </div>

            <Textarea
              label="Stack Trace / Failure Snippet"
              rows={4}
              value={stackTrace}
              onChange={(e) => setStackTrace(e.target.value)}
              placeholder="AssertionFailedError: expected <5000.00> but was <10000.00>"
              className="font-mono text-xs"
            />

            <div className="flex justify-between items-center pt-4 border-t border-surface-border">
              <Button
                variant="ghost"
                size="sm"
                icon={RotateCcw}
                onClick={handleClear}
              >
                Clear Form
              </Button>

              <Button
                type="submit"
                variant="primary"
                size="md"
                loading={loading}
                icon={ArrowRight}
              >
                {loading ? 'Submitting & Launching...' : 'Submit & Launch Investigation'}
              </Button>
            </div>
          </form>
        </Card>

        {/* Informational Sidebar Card */}
        <div className="space-y-6">
          <Card className="space-y-4">
            <div className="flex items-center space-x-2 text-brand border-b border-surface-border pb-3">
              <Layers className="w-5 h-5" />
              <h3 className="text-sm font-bold text-txt-primary">How the Investigation Works</h3>
            </div>

            <div className="space-y-3 text-xs">
              {[
                { num: '1', text: 'Repository is cloned into an isolated workspace via JGit.' },
                { num: '2', text: 'ProjectProfile & language ASTs are parsed and indexed.' },
                { num: '3', text: 'Gemini classifies bug category, severity, & candidate files.' },
                { num: '4', text: 'A reproduction unit test is generated.' },
                { num: '5', text: 'Test is executed inside a Docker sandbox container.' },
                { num: '6', text: 'Stack trace failure output is captured to find root cause.' },
                { num: '7', text: 'Structured line replacement patch is generated & applied.' },
                { num: '8', text: 'Reproduction test & regression suite are re-verified.' },
              ].map((step) => (
                <div key={step.num} className="flex space-x-3 items-start">
                  <span className="w-5 h-5 rounded-full bg-surface-hover text-brand border border-surface-border text-[11px] font-mono font-bold flex items-center justify-center shrink-0 mt-0.5">
                    {step.num}
                  </span>
                  <span className="text-txt-secondary leading-snug">{step.text}</span>
                </div>
              ))}
            </div>
          </Card>

          <Card className="p-4 bg-brand/5 border border-brand/20 space-y-2">
            <div className="flex items-center space-x-2 text-brand text-xs font-bold">
              <Cpu className="w-4 h-4" />
              <span>Empirical Execution Guarantee</span>
            </div>
            <p className="text-[11px] text-txt-secondary leading-relaxed">
              Every patch generated by Gemini must pass its reproduction test and 0 regression failures in Docker before status becomes VERIFIED.
            </p>
          </Card>
        </div>
      </div>
    </div>
  );
}
