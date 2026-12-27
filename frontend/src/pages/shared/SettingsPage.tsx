import React, { useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { CheckCircle2, Mail, ShieldCheck } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Field';
import { Badge, Card } from '../../components/ui/Primitives';
import { PageHeader } from '../../components/ui/Feedback';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';

export function SettingsPage() {
  const { user, logout } = useAuth();
  const toast = useToast();

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [formError, setFormError] = useState('');

  const changePassword = useMutation({
    mutationFn: async () => api.post('/auth/change-password', { currentPassword, newPassword }),
    onSuccess: async () => {
      toast.success('Password updated', 'Please sign in again with your new password.');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      await logout();
    },
    onError: (err) => setFormError(getErrorMessage(err)),
  });

  const resendVerification = useMutation({
    mutationFn: async () => api.post('/auth/resend-verification', { email: user?.email }),
    onSuccess: () => toast.success('Verification email sent', 'Check your inbox or Mailpit (http://localhost:8025).'),
    onError: (err) => toast.error('Could not resend email', getErrorMessage(err)),
  });

  const handlePasswordSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setFormError('');
    if (newPassword.length < 8) {
      setFormError('New password must be at least 8 characters.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setFormError('New password and confirmation do not match.');
      return;
    }
    changePassword.mutate();
  };

  if (!user) return null;

  return (
    <AppShell>
      <PageHeader
        title="Account Settings"
        description="Manage your security credentials, email verification status, and session settings."
      />

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <Card className="p-6">
            <div className="flex items-center gap-2 text-sm font-semibold text-ink">
              <ShieldCheck className="h-4 w-4 text-accent" />
              Change Password
            </div>
            <p className="mt-1 text-xs text-ink-muted">
              Updating your password revokes all active refresh tokens across other devices.
            </p>
            <form onSubmit={handlePasswordSubmit} className="mt-5 max-w-md space-y-4">
              {formError && (
                <div className="rounded-lg border border-rose-500/30 bg-rose-500/10 px-3 py-2 text-xs text-rose-600 dark:text-rose-400">
                  {formError}
                </div>
              )}
              <Input
                label="Current password"
                type="password"
                required
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                autoComplete="current-password"
              />
              <Input
                label="New password"
                type="password"
                required
                minLength={8}
                hint="Minimum 8 characters"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                autoComplete="new-password"
              />
              <Input
                label="Confirm new password"
                type="password"
                required
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                autoComplete="new-password"
              />
              <Button type="submit" loading={changePassword.isPending}>
                Update Password
              </Button>
            </form>
          </Card>
        </div>

        <div className="space-y-4">
          <Card className="p-5">
            <h2 className="text-sm font-semibold text-ink">Account Overview</h2>
            <dl className="mt-4 space-y-3 text-xs">
              <div>
                <dt className="text-ink-muted">Full Name</dt>
                <dd className="mt-0.5 font-medium text-ink">{user.fullName}</dd>
              </div>
              <div>
                <dt className="text-ink-muted">Email</dt>
                <dd className="mt-0.5 font-mono text-ink">{user.email}</dd>
              </div>
              <div>
                <dt className="text-ink-muted">Role</dt>
                <dd className="mt-1"><Badge tone="accent">{user.role}</Badge></dd>
              </div>
              <div>
                <dt className="text-ink-muted">Email Verification</dt>
                <dd className="mt-1">
                  {user.emailVerified ? (
                    <Badge tone="success">
                      <CheckCircle2 className="h-3 w-3" /> Verified
                    </Badge>
                  ) : (
                    <div className="space-y-2">
                      <Badge tone="warning">Unverified</Badge>
                      <Button
                        variant="outline"
                        size="sm"
                        className="w-full"
                        loading={resendVerification.isPending}
                        onClick={() => resendVerification.mutate()}
                      >
                        <Mail className="h-3.5 w-3.5" />
                        Resend Verification Email
                      </Button>
                    </div>
                  )}
                </dd>
              </div>
            </dl>
          </Card>
        </div>
      </div>
    </AppShell>
  );
}
