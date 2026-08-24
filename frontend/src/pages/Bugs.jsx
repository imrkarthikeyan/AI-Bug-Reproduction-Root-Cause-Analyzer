import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { bugApi } from '../api/client';
import { Bug, Plus, Search, Filter, ArrowRight } from 'lucide-react';
import Button from '../components/Button';
import Card from '../components/Card';
import { Input, Select } from '../components/Input';
import { StatusBadge } from '../components/Badge';
import { TableSkeleton } from '../components/Skeleton';
import { EmptyState } from '../components/EmptyState';

export default function Bugs() {
  const [bugs, setBugs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const navigate = useNavigate();

  useEffect(() => {
    loadBugs();
  }, []);

  const loadBugs = async () => {
    try {
      const res = await bugApi.list();
      setBugs(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const filteredBugs = bugs.filter((bug) => {
    const matchesSearch =
      bug.title.toLowerCase().includes(search.toLowerCase()) ||
      (bug.repositoryName && bug.repositoryName.toLowerCase().includes(search.toLowerCase()));
    const matchesStatus = statusFilter === 'ALL' || bug.status === statusFilter;
    return matchesSearch && matchesStatus;
  });

  return (
    <div className="space-y-6 max-w-7xl mx-auto">
      {/* Header */}
      <div className="flex flex-col sm:flex-row justify-between sm:items-center gap-4">
        <div>
          <h1 className="text-2xl font-bold text-txt-primary flex items-center space-x-2">
            <Bug className="w-6 h-6 text-brand" />
            <span>Bug Investigations</span>
          </h1>
          <p className="text-xs text-txt-muted mt-1">
            Track AI bug reproduction status, AST localizations, and verified patches
          </p>
        </div>

        <Button
          variant="primary"
          size="sm"
          icon={Plus}
          onClick={() => navigate('/bugs/new')}
        >
          New Bug Report
        </Button>
      </div>

      {/* Filter Controls Bar */}
      <Card className="p-4 flex flex-col sm:flex-row items-center gap-4">
        <div className="flex-1 w-full">
          <Input
            icon={Search}
            placeholder="Search by bug title or repository name..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>

        <div className="w-full sm:w-48">
          <Select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
          >
            <option value="ALL">All Statuses</option>
            <option value="VERIFIED">VERIFIED FIX</option>
            <option value="REPRODUCED">REPRODUCED</option>
            <option value="ANALYZING">ANALYZING</option>
            <option value="FAILED">FAILED</option>
          </Select>
        </div>
      </Card>

      {/* Investigation List */}
      {loading ? (
        <TableSkeleton rows={5} />
      ) : filteredBugs.length === 0 ? (
        <EmptyState
          title="No investigations found"
          description={search ? "No bugs matched your filter criteria." : "Submit your first bug report to launch an AI investigation."}
          actionLabel={search ? undefined : "Start New Investigation"}
          onAction={search ? undefined : () => navigate('/bugs/new')}
        />
      ) : (
        <div className="space-y-3">
          {filteredBugs.map((bug) => (
            <Card
              key={bug.id}
              hover
              onClick={() => navigate(`/bugs/${bug.id}/analysis`)}
              className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 group"
            >
              <div className="space-y-2 flex-1">
                <div className="flex flex-wrap items-center gap-3">
                  <h3 className="font-bold text-txt-primary text-base group-hover:text-brand transition">
                    {bug.title}
                  </h3>
                  <StatusBadge status={bug.status} />
                </div>

                <p className="text-xs text-txt-secondary line-clamp-2 leading-relaxed">
                  {bug.description || 'No detailed description provided.'}
                </p>

                <div className="flex flex-wrap items-center gap-3 text-xs font-mono text-txt-muted pt-1">
                  <span>Repo: {bug.repositoryName}</span>
                  <span>•</span>
                  <span>Env: {bug.environment || 'Java 21'}</span>
                  <span>•</span>
                  <span>Created {new Date(bug.createdAt).toLocaleString()}</span>
                </div>
              </div>

              <div className="flex items-center space-x-2 text-brand font-semibold text-xs shrink-0 group-hover:translate-x-1 transition">
                <span>View Control Center</span>
                <ArrowRight className="w-4 h-4" />
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
