import React, { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CheckCircle2 } from 'lucide-react';
import { BrandMark } from '../../components/layout/BrandMark';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Field';
import { Card } from '../../components/ui/Primitives';
import { api, getErrorMessage } from '../../lib/api';

export function ResetPasswordPage() {
  const [params] = useSearchParams();
  const [token, setToken] = useState(params.get('token') || '');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [done, setDone] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      await api.post('/auth/reset-password', { token, newPassword: password });
      setDone(true);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen flex-col bg-surface-subtle">
      <header className="flex h-16 items-center px-6">
        <Link to="/"><BrandMark /></Link>
      </header>
      <div className="flex flex-1 items-center justify-center p-4">
        <Card className="w-full max-w-md p-6">
          {done ? (
            <div className="text-center py-4">
              <CheckCircle2 className="mx-auto h-10 w-10 text-emerald-500" />
              <h1 className="mt-4 text-lg font-semibold text-ink">Password updated</h1>
              <p className="mt-2 text-xs text-ink-muted">You can now sign in using your new password.</p>
              <Link to="/login" className="mt-6 block">
                <Button className="w-full">Go to sign in</Button>
              </Link>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-4">
              <h1 className="text-xl font-semibold text-ink">Set a new password</h1>
              {error && <p className="rounded-lg bg-rose-500/10 p-2.5 text-xs text-rose-500">{error}</p>}
              <Input label="Reset token" required value={token} onChange={(e) => setToken(e.target.value)} />
              <Input label="New password" type="password" required minLength={8} value={password} onChange={(e) => setPassword(e.target.value)} />
              <Button type="submit" className="w-full" loading={loading}>Update password</Button>
            </form>
          )}
        </Card>
      </div>
    </div>
  );
}
