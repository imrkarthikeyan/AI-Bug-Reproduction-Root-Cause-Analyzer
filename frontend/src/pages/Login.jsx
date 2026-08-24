import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authApi } from '../api/client';
import { Cpu, Lock, Mail, ArrowRight, Eye, EyeOff, ShieldCheck } from 'lucide-react';
import Button from '../components/Button';
import { Input } from '../components/Input';
import { ErrorState } from '../components/EmptyState';

export default function Login({ onLogin }) {
  const [email, setEmail] = useState('developer@example.com');
  const [password, setPassword] = useState('password123');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authApi.login({ email, password });
      onLogin(res.data);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid email or password. Please check your credentials.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="w-full max-w-md space-y-6">
      {/* Product Branding Header */}
      <div className="text-center space-y-3">
        <div className="inline-flex p-3 rounded-2xl bg-brand/10 text-brand border border-brand/30 shadow-brand-glow">
          <Cpu className="w-8 h-8" />
        </div>
        <div>
          <h1 className="text-2xl font-extrabold text-txt-primary tracking-tight">AI Bug Analyzer</h1>
          <p className="text-xs text-brand font-mono mt-1">AUTONOMOUS DEBUGGING SANDBOX</p>
        </div>
        <p className="text-sm text-txt-secondary max-w-xs mx-auto">
          "Reproduce bugs. Find root causes. Verify AI-generated fixes."
        </p>
      </div>

      {/* Login Card */}
      <div className="glass-panel p-8 rounded-2xl border border-surface-borderLight space-y-6 shadow-panel">
        <div className="border-b border-surface-border pb-4">
          <h2 className="text-lg font-bold text-txt-primary">Sign In</h2>
          <p className="text-xs text-txt-muted mt-0.5">Enter your credentials to access the debugging workspace</p>
        </div>

        {error && <ErrorState message={error} />}

        <form onSubmit={handleSubmit} className="space-y-4">
          <Input
            label="Email Address"
            type="email"
            required
            icon={Mail}
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="developer@example.com"
          />

          <div className="space-y-1.5 w-full">
            <label className="block text-xs font-semibold text-txt-secondary uppercase tracking-wider">
              Password
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-txt-muted">
                <Lock className="w-4 h-4" />
              </div>
              <input
                type={showPassword ? 'text' : 'password'}
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full bg-surface-bg border border-surface-border rounded-xl pl-10 pr-10 py-2.5 text-sm text-txt-primary placeholder-txt-muted focus:outline-none focus:border-brand focus:ring-1 focus:ring-brand/30 transition duration-150"
                placeholder="••••••••"
              />
              <button
                type="button"
                onClick={() => setShowPassword(!showPassword)}
                className="absolute inset-y-0 right-0 pr-3 flex items-center text-txt-muted hover:text-txt-primary"
              >
                {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>
          </div>

          <div className="flex items-center justify-between text-xs pt-1">
            <label className="flex items-center space-x-2 text-txt-muted cursor-pointer">
              <input
                type="checkbox"
                checked={rememberMe}
                onChange={(e) => setRememberMe(e.target.checked)}
                className="rounded border-surface-border bg-surface-bg text-brand focus:ring-brand"
              />
              <span>Remember me</span>
            </label>
            <span className="text-txt-muted hover:text-brand cursor-pointer">Forgot password?</span>
          </div>

          <Button
            type="submit"
            variant="primary"
            size="md"
            loading={loading}
            icon={ArrowRight}
            className="w-full mt-4"
          >
            {loading ? 'Signing in...' : 'Sign In to Workspace'}
          </Button>
        </form>

        <div className="text-center pt-4 border-t border-surface-border text-xs text-txt-muted">
          Don't have an account?{' '}
          <Link to="/register" className="text-brand font-semibold hover:underline">
            Create an account
          </Link>
        </div>
      </div>

      <div className="text-center text-[11px] text-txt-muted flex items-center justify-center space-x-2">
        <ShieldCheck className="w-3.5 h-3.5 text-status-success" />
        <span>Docker Container Isolated Execution</span>
      </div>
    </div>
  );
}
