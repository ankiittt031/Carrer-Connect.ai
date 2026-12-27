import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { GraduationCap, Building2, ArrowRight } from 'lucide-react';
import { BrandMark } from '../../components/layout/BrandMark';
import { ThemeToggle } from '../../components/layout/ThemeToggle';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Field';
import { Card } from '../../components/ui/Primitives';
import { getHomePathForRole, useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { getErrorMessage } from '../../lib/api';
import { cn } from '../../lib/utils';

export function RegisterPage() {
  const [params] = useSearchParams();
  const initialRole = params.get('role') === 'RECRUITER' ? 'RECRUITER' : 'STUDENT';

  const { registerStudent, registerRecruiter } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [role, setRole] = useState<'STUDENT' | 'RECRUITER'>(initialRole);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    rollNumber: '',
    university: '',
    degree: 'B.Tech',
    branch: 'Computer Science',
    graduationYear: '2026',
    cgpa: '',
    companyName: '',
    industry: '',
    companyWebsite: '',
    designation: '',
  });

  const update = (key: string, val: string) => setForm((f) => ({ ...f, [key]: val }));

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      let user;
      if (role === 'STUDENT') {
        user = await registerStudent({
          fullName: form.fullName,
          email: form.email,
          password: form.password,
          rollNumber: form.rollNumber || undefined,
          university: form.university || undefined,
          degree: form.degree || undefined,
          branch: form.branch || undefined,
          graduationYear: form.graduationYear ? Number(form.graduationYear) : undefined,
          cgpa: form.cgpa ? Number(form.cgpa) : undefined,
        });
        toast.success('Account created', 'Welcome to CareerConnect!');
      } else {
        user = await registerRecruiter({
          fullName: form.fullName,
          email: form.email,
          password: form.password,
          companyName: form.companyName,
          industry: form.industry || undefined,
          companyWebsite: form.companyWebsite || undefined,
          designation: form.designation || undefined,
        });
        toast.success('Recruiter account created', 'Your account is pending placement cell verification.');
      }
      navigate(getHomePathForRole(user.role), { replace: true });
    } catch (err) {
      setError(getErrorMessage(err));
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

      <div className="flex flex-1 items-center justify-center p-4 pb-12">
        <div className="w-full max-w-xl">
          <div className="mb-6 text-center">
            <h1 className="text-2xl font-semibold tracking-tight text-ink">Create your account</h1>
            <p className="mt-1.5 text-sm text-ink-muted">Choose your workspace role to get started.</p>
          </div>

          <Card className="p-6">
            <div className="mb-6 grid grid-cols-2 gap-2 rounded-xl border border-line bg-surface-subtle p-1">
              {[
                { id: 'STUDENT' as const, label: 'Student', icon: GraduationCap },
                { id: 'RECRUITER' as const, label: 'Recruiter', icon: Building2 },
              ].map((opt) => {
                const Icon = opt.icon;
                const active = role === opt.id;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => setRole(opt.id)}
                    className={cn(
                      'flex items-center justify-center gap-2 rounded-lg py-2 text-sm font-medium transition',
                      active
                        ? 'bg-surface text-ink shadow-subtle border border-line'
                        : 'text-ink-muted hover:text-ink'
                    )}
                  >
                    <Icon className="h-4 w-4" />
                    {opt.label}
                  </button>
                );
              })}
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              {error && (
                <div className="rounded-lg border border-rose-500/30 bg-rose-500/10 px-3 py-2 text-xs text-rose-600 dark:text-rose-400">
                  {error}
                </div>
              )}

              <div className="grid gap-4 sm:grid-cols-2">
                <Input label="Full name" required value={form.fullName} onChange={(e) => update('fullName', e.target.value)} />
                <Input label="Email address" type="email" required value={form.email} onChange={(e) => update('email', e.target.value)} />
              </div>

              <Input
                label="Password"
                type="password"
                required
                minLength={8}
                hint="Minimum 8 characters"
                value={form.password}
                onChange={(e) => update('password', e.target.value)}
              />

              {role === 'STUDENT' ? (
                <>
                  <div className="grid gap-4 sm:grid-cols-2">
                    <Input label="University" value={form.university} onChange={(e) => update('university', e.target.value)} placeholder="NIT / IIT / University" />
                    <Input label="Roll number" value={form.rollNumber} onChange={(e) => update('rollNumber', e.target.value)} placeholder="CS2026-102" />
                  </div>
                  <div className="grid gap-4 sm:grid-cols-3">
                    <Input label="Degree" value={form.degree} onChange={(e) => update('degree', e.target.value)} placeholder="B.Tech" />
                    <Input label="Graduation year" type="number" min={2000} max={2040} value={form.graduationYear} onChange={(e) => update('graduationYear', e.target.value)} />
                    <Input label="CGPA (0–10)" type="number" step="0.01" min={0} max={10} value={form.cgpa} onChange={(e) => update('cgpa', e.target.value)} placeholder="8.50" />
                  </div>
                </>
              ) : (
                <>
                  <div className="grid gap-4 sm:grid-cols-2">
                    <Input label="Company name" required value={form.companyName} onChange={(e) => update('companyName', e.target.value)} />
                    <Input label="Industry" value={form.industry} onChange={(e) => update('industry', e.target.value)} placeholder="Cloud / FinTech / SaaS" />
                  </div>
                  <div className="grid gap-4 sm:grid-cols-2">
                    <Input label="Designation" value={form.designation} onChange={(e) => update('designation', e.target.value)} placeholder="Technical Recruiter" />
                    <Input label="Company website" value={form.companyWebsite} onChange={(e) => update('companyWebsite', e.target.value)} placeholder="https://company.com" />
                  </div>
                </>
              )}

              <Button type="submit" className="w-full" loading={submitting}>
                Create {role === 'STUDENT' ? 'student' : 'recruiter'} account
                <ArrowRight className="h-4 w-4" />
              </Button>
            </form>

            <p className="mt-5 text-center text-xs text-ink-muted">
              Already have an account?{' '}
              <Link to="/login" className="font-medium text-accent hover:underline">
                Sign in
              </Link>
            </p>
          </Card>
        </div>
      </div>
    </div>
  );
}
