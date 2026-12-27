import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { BrandMark } from '../../components/layout/BrandMark';
import { ThemeToggle } from '../../components/layout/ThemeToggle';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Field';
import { Card } from '../../components/ui/Primitives';
import { getHomePathForRole, useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { getErrorMessage } from '../../lib/api';

export function LoginPage() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError('');
    setSubmitting(true);
    try {
      const user = await login(email, password);
      toast.success('Welcome back', `Signed in as ${user.fullName}`);
      navigate(getHomePathForRole(user.role), { replace: true });
    } catch (err) {
      setFormError(getErrorMessage(err, 'Invalid email or password'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen flex-col bg-surface-subtle">
      <header className="flex h-16 items-center justify-between px-6">
        <Link to="/">
          <BrandMark />
        </Link>
        <ThemeToggle />
      </header>

      <div className="flex flex-1 items-center justify-center p-4">
        <div className="w-full max-w-md">
          <div className="mb-6 text-center">
            <h1 className="text-2xl font-semibold tracking-tight text-ink">Sign in to CareerConnect</h1>
            <p className="mt-1.5 text-sm text-ink-muted">
              Access your student, recruiter, or placement cell workspace.
            </p>
          </div>

          <Card className="p-6">
            <form onSubmit={handleSubmit} className="space-y-4">
              {formError && (
                <div className="rounded-lg border border-rose-500/30 bg-rose-500/10 px-3 py-2 text-xs text-rose-600 dark:text-rose-400">
                  {formError}
                </div>
              )}

              <Input
                label="Email address"
                type="email"
                required
                placeholder="you@university.edu"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                autoComplete="email"
              />

              <div className="space-y-1">
                <Input
                  label="Password"
                  type="password"
                  required
                  placeholder="••••••••"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  autoComplete="current-password"
                />
                <div className="flex justify-end">
                  <Link to="/forgot-password" className="text-xs font-medium text-accent hover:underline">
                    Forgot password?
                  </Link>
                </div>
              </div>

              <Button type="submit" className="w-full" loading={submitting}>
                Sign in
                <ArrowRight className="h-4 w-4" />
              </Button>
            </form>

            <div className="mt-6 border-t border-line pt-4">
              <p className="text-center text-xs text-ink-muted">
                Don&apos;t have an account?{' '}
                <Link to="/register" className="font-medium text-accent hover:underline">
                  Create one
                </Link>
              </p>
            </div>
          </Card>

          <p className="mt-4 text-center text-[11px] text-ink-muted">
            Demo credentials are documented in <span className="font-mono">docs/DEMO_CREDENTIALS.md</span>.
          </p>
        </div>
      </div>
    </div>
  );
}
