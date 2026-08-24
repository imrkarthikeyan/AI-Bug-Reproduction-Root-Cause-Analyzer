import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authApi } from '../api/client';
import { Cpu, Lock, Mail, User, ArrowRight, Eye, EyeOff, ShieldCheck } from 'lucide-react';
import Button from '../components/Button';
import { Input } from '../components/Input';
import { ErrorState } from '../components/EmptyState';

export default function Register({ onLogin }) {
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const getPasswordStrength = (pass) => {
    if (!pass) return { score: 0, label: '', color: '' };
    if (pass.length < 6) return { score: 1, label: 'Weak', color: 'bg-status-error' };
    if (pass.length < 10) return { score: 2, label: 'Moderate', color: 'bg-status-warning' };
    return { score: 3, label: 'Strong', color: 'bg-status-success' };
  };

  const strength = getPasswordStrength(password);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (password !== confirmPassword) {
      setError('Passwords do not match. Please verify your password entry.');
      return;
    }

    setLoading(true);
    try {
      const res = await authApi.register({ fullName, email, password });
      onLogin(res.data);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed. Email may already be registered.');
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
          "Create your account to start automated bug investigations."
        </p>
      </div>

      {/* Register Card */}
      <div className="glass-panel p-8 rounded-2xl border border-surface-borderLight space-y-6 shadow-panel">
        <div className="border-b border-surface-border pb-4">
          <h2 className="text-lg font-bold text-txt-primary">Create Account</h2>
          <p className="text-xs text-txt-muted mt-0.5">Access multi-language AST analysis & Docker sandbox verification</p>
        </div>

        {error && <ErrorState message={error} />}

        <form onSubmit={handleSubmit} className="space-y-4">
          <Input
            label="Full Name"
            type="text"
            required
            icon={User}
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            placeholder="John Doe"
          />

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
            {password && (
              <div className="flex items-center space-x-2 pt-1">
                <div className="flex-1 h-1 bg-surface-bg rounded-full overflow-hidden flex space-x-1">
                  <div className={`h-full ${strength.score >= 1 ? strength.color : 'bg-transparent'} w-1/3`}></div>
                  <div className={`h-full ${strength.score >= 2 ? strength.color : 'bg-transparent'} w-1/3`}></div>
                  <div className={`h-full ${strength.score >= 3 ? strength.color : 'bg-transparent'} w-1/3`}></div>
                </div>
                <span className="text-[10px] font-mono text-txt-muted">{strength.label}</span>
              </div>
            )}
          </div>

          <Input
            label="Confirm Password"
            type={showPassword ? 'text' : 'password'}
            required
            icon={Lock}
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            placeholder="••••••••"
          />

          <Button
            type="submit"
            variant="primary"
            size="md"
            loading={loading}
            icon={ArrowRight}
            className="w-full mt-4"
          >
            {loading ? 'Creating Account...' : 'Register Account'}
          </Button>
        </form>

        <div className="text-center pt-4 border-t border-surface-border text-xs text-txt-muted">
          Already have an account?{' '}
          <Link to="/login" className="text-brand font-semibold hover:underline">
            Sign in here
          </Link>
        </div>
      </div>
    </div>
  );
}
