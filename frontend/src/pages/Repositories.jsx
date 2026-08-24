import React, { useEffect, useState } from 'react';
import { repoApi } from '../api/client';
import { GitBranch, Plus, Database, CheckCircle2, Globe, ShieldCheck } from 'lucide-react';
import Button from '../components/Button';
import Card from '../components/Card';
import Modal from '../components/Modal';
import { Input } from '../components/Input';
import { TableSkeleton } from '../components/Skeleton';
import { EmptyState } from '../components/EmptyState';

export default function Repositories() {
  const [repositories, setRepositories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [name, setName] = useState('');
  const [url, setUrl] = useState('');
  const [branch, setBranch] = useState('main');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    loadRepositories();
  }, []);

  const loadRepositories = async () => {
    try {
      const res = await repoApi.list();
      setRepositories(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const handleCreateDemo = async () => {
    try {
      await repoApi.createDemo();
      loadRepositories();
    } catch (err) {
      console.error(err);
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      setSubmitting(true);
      await repoApi.create({ name, url, branch, isDemo: false });
      setShowModal(false);
      setName('');
      setUrl('');
      setBranch('main');
      loadRepositories();
    } catch (err) {
      console.error(err);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6 max-w-7xl mx-auto">
      {/* Header Bar */}
      <div className="flex flex-col sm:flex-row justify-between sm:items-center gap-4">
        <div>
          <h1 className="text-2xl font-bold text-txt-primary flex items-center space-x-2">
            <GitBranch className="w-6 h-6 text-brand" />
            <span>Repository Hub</span>
          </h1>
          <p className="text-xs text-txt-muted mt-1">
            Connect Git repositories for automated JGit cloning, language detection, & AST parsing
          </p>
        </div>

        <div className="flex items-center space-x-3">
          <Button
            variant="secondary"
            size="sm"
            icon={Database}
            onClick={handleCreateDemo}
          >
            Load Embedded Demo Repo
          </Button>
          <Button
            variant="primary"
            size="sm"
            icon={Plus}
            onClick={() => setShowModal(true)}
          >
            Add Repository
          </Button>
        </div>
      </div>

      {/* Repositories Cards Grid */}
      {loading ? (
        <TableSkeleton rows={3} />
      ) : repositories.length === 0 ? (
        <EmptyState
          title="No connected repositories"
          description="Connect a GitHub repository or load the embedded demo repo to begin."
          actionLabel="Load Demo Repository"
          onAction={handleCreateDemo}
          icon={GitBranch}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {repositories.map((repo) => (
            <Card key={repo.id} className="space-y-4 flex flex-col justify-between">
              <div className="space-y-3">
                <div className="flex justify-between items-start">
                  <span
                    className={`text-[10px] uppercase font-mono font-bold px-2 py-0.5 rounded-full border ${
                      repo.isDemo
                        ? 'bg-status-warningBg text-status-warning border-status-warningBorder'
                        : 'bg-brand/10 text-brand border-brand/30'
                    }`}
                  >
                    {repo.isDemo ? 'Embedded Demo' : 'GitHub Repository'}
                  </span>
                  <GitBranch className="w-5 h-5 text-txt-muted" />
                </div>

                <h3 className="font-bold text-txt-primary text-base">{repo.name}</h3>

                <div className="space-y-1 text-xs font-mono text-txt-secondary bg-surface-bg p-3 rounded-xl border border-surface-border">
                  <div className="truncate">
                    <span className="text-txt-muted">URL:</span> {repo.url}
                  </div>
                  <div>
                    <span className="text-txt-muted">Branch:</span> {repo.branch}
                  </div>
                </div>
              </div>

              <div className="text-xs text-txt-muted flex items-center justify-between pt-3 border-t border-surface-border">
                <span>Added {new Date(repo.createdAt).toLocaleDateString()}</span>
                <span className="flex items-center space-x-1 text-status-success font-medium">
                  <ShieldCheck className="w-3.5 h-3.5" />
                  <span>Sandbox Ready</span>
                </span>
              </div>
            </Card>
          ))}
        </div>
      )}

      {/* Add Repository Modal */}
      <Modal
        isOpen={showModal}
        onClose={() => setShowModal(false)}
        title="Add GitHub Repository"
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Repository Name"
            type="text"
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="e.g. spring-banking-service"
          />

          <Input
            label="GitHub / Git Clone URL"
            type="text"
            required
            value={url}
            onChange={(e) => setUrl(e.target.value)}
            placeholder="https://github.com/org/repo.git"
          />

          <Input
            label="Branch"
            type="text"
            value={branch}
            onChange={(e) => setBranch(e.target.value)}
            placeholder="main"
          />

          <div className="flex justify-end space-x-3 pt-4 border-t border-surface-border">
            <Button variant="ghost" size="sm" onClick={() => setShowModal(false)}>
              Cancel
            </Button>
            <Button variant="primary" size="sm" type="submit" loading={submitting}>
              Connect Repository
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
