import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, ArrowLeft } from 'lucide-react';
import { BrandMark } from '../../components/layout/BrandMark';
import { ThemeToggle } from '../../components/layout/ThemeToggle';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Field';
import { Card } from '../../components/ui/Primitives';
import { api, getErrorMessage } from '../../lib/api';

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [sent, setSent] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      await api.post('/auth/forgot-password', { email });
      setSent(true);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen flex-col bg-surface-subtle">
      <header className="flex h-16 items-center justify-between px-6">
        <Link to="/"><BrandMark /></Link>
        <ThemeToggle />
      </header>
      <div className="flex flex-1 items-center justify-center p-4">
        <Card className="w-full max-w-md p-6">
          {sent ? (
            <div className="text-center py-4">
              <CheckCircle2 className="mx-auto h-10 w-10 text-emerald-500" />
              <h1 className="mt-4 text-lg font-semibold text-ink">Check your inbox</h1>
              <p className="mt-2 text-xs text-ink-secondary">
                If an account exists for <span className="font-medium text-ink">{email}</span>, we&apos;ve sent a password reset link.
              </p>
              <Link to="/login" className="mt-6 block">
                <Button variant="outline" className="w-full">Back to sign in</Button>
              </Link>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <h1 className="text-xl font-semibold text-ink">Reset your password</h1>
                <p className="mt-1 text-xs text-ink-muted">
                  Enter your account email and we&apos;ll send you a secure reset link.
                </p>
              </div>
              {error && <p className="text-xs text-rose-500">{error}</p>}
              <Input label="Email address" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
              <Button type="submit" className="w-full" loading={loading}>Send reset link</Button>
              <Link to="/login" className="flex items-center justify-center gap-1 text-xs text-ink-muted hover:text-ink">
                <ArrowLeft className="h-3.5 w-3.5" /> Back to sign in
              </Link>
            </form>
          )}
        </Card>
      </div>
    </div>
  );
}
