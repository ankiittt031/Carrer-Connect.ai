import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  ArrowRight,
  BarChart3,
  Briefcase,
  Building2,
  CheckCircle2,
  ShieldCheck,
  Sparkles,
  Users,
  XCircle,
  Calendar,
  FileSearch,
  Lock,
} from 'lucide-react';
import { PublicNavbar } from '../../components/layout/PublicNavbar';
import { Button } from '../../components/ui/Button';
import { Badge, Card } from '../../components/ui/Primitives';
import { api } from '../../lib/api';
import { formatEnumLabel, formatSalaryRange } from '../../lib/utils';
import type { ApiResponse, JobSummary, PagedResponse, PublicStats } from '../../types/api';

export function LandingPage() {
  const { data: stats } = useQuery({
    queryKey: ['analytics', 'public'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PublicStats>>('/analytics/public');
      return res.data.data;
    },
  });

  const { data: featuredJobs } = useQuery({
    queryKey: ['jobs', 'featured'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PagedResponse<JobSummary>>>('/jobs', {
        params: { page: 0, size: 3, sortBy: 'createdAt', sortDir: 'desc' },
      });
      return res.data.data.content;
    },
  });

  return (
    <div className="min-h-screen bg-surface-subtle text-ink">
      <PublicNavbar />

      {/* Hero */}
      <section className="relative overflow-hidden border-b border-line bg-surface">
        <div className="bg-dot-grid pointer-events-none absolute inset-0 opacity-60" />
        <div className="relative mx-auto max-w-7xl px-4 py-20 sm:px-6 lg:px-8 lg:py-28">
          <div className="mx-auto max-w-3xl text-center">
            <Badge tone="accent" className="mb-5 px-3 py-1 text-xs">
              <Sparkles className="h-3 w-3" />
              Enterprise University Placement Platform
            </Badge>
            <h1 className="text-4xl font-semibold tracking-tight text-ink sm:text-5xl lg:text-6xl">
              Campus recruiting,{' '}
              <span className="text-accent">engineered with clarity.</span>
            </h1>
            <p className="mx-auto mt-6 max-w-2xl text-base text-ink-secondary sm:text-lg">
              Unify student portfolios, rule-based eligibility checks, recruiter hiring pipelines,
              interview scheduling, and live placement analytics inside one production-ready platform.
            </p>
            <div className="mt-9 flex flex-col items-center justify-center gap-3 sm:flex-row">
              <Link to="/register">
                <Button size="lg" className="w-full sm:w-auto">
                  Start your placement journey
                  <ArrowRight className="h-4 w-4" />
                </Button>
              </Link>
              <Link to="/jobs">
                <Button variant="outline" size="lg" className="w-full sm:w-auto">
                  Explore open roles
                </Button>
              </Link>
            </div>
          </div>

          {/* Live Platform Stats */}
          <div className="mx-auto mt-16 grid max-w-4xl grid-cols-2 gap-4 sm:grid-cols-4">
            {[
              { label: 'Registered Students', value: stats?.totalStudents ?? '—', icon: Users },
              { label: 'Verified Companies', value: stats?.verifiedCompanies ?? '—', icon: Building2 },
              { label: 'Active Job Roles', value: stats?.activeJobs ?? '—', icon: Briefcase },
              { label: 'Total Selections', value: stats?.totalSelections ?? '—', icon: CheckCircle2 },
            ].map((item) => {
              const Icon = item.icon;
              return (
                <div
                  key={item.label}
                  className="rounded-xl border border-line bg-surface/90 p-5 text-center backdrop-blur-sm"
                >
                  <Icon className="mx-auto h-4 w-4 text-accent" />
                  <p className="mt-2 tabular-nums text-2xl font-semibold text-ink">{item.value}</p>
                  <p className="mt-0.5 text-xs text-ink-muted">{item.label}</p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* Eligibility Engine Showcase */}
      <section id="eligibility" className="mx-auto max-w-7xl px-4 py-20 sm:px-6 lg:px-8">
        <div className="grid items-center gap-12 lg:grid-cols-2">
          <div>
            <p className="font-mono text-xs font-medium uppercase tracking-wider text-accent">
              Rule-Based Eligibility Engine
            </p>
            <h2 className="mt-3 text-3xl font-semibold tracking-tight text-ink">
              Transparent criteria before every application.
            </h2>
            <p className="mt-4 text-sm leading-relaxed text-ink-secondary">
              Instead of opaque rejections, CareerConnect evaluates six independent strategy rules—CGPA
              threshold, active backlogs, degree program, graduation batch, mandatory technical skills,
              and experience—returning an auditable snapshot saved with every application.
            </p>
            <div className="mt-6 space-y-3 text-sm text-ink-secondary">
              {[
                'Instant pass/fail breakdown with exact required vs. actual values',
                'Database-enforced duplicate application prevention',
                'Historical eligibility snapshot preserved for placement cell audits',
              ].map((pt) => (
                <div key={pt} className="flex items-center gap-2.5">
                  <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-500" />
                  <span>{pt}</span>
                </div>
              ))}
            </div>
          </div>

          <Card className="p-5 sm:p-6">
            <div className="flex items-center justify-between border-b border-line pb-4">
              <div>
                <p className="text-sm font-semibold text-ink">Backend Engineer — Java & Spring Boot</p>
                <p className="text-xs text-ink-muted">Apex Cloud Systems • Eligibility Preview</p>
              </div>
              <Badge tone="success">Score: 83.3%</Badge>
            </div>
            <div className="mt-4 space-y-2.5">
              {[
                { label: 'Minimum CGPA', req: '>= 7.50', actual: '8.92', ok: true },
                { label: 'Active Backlogs', req: '<= 0', actual: '0', ok: true },
                { label: 'Degree Program', req: 'B.Tech, M.Tech, MCA', actual: 'B.Tech', ok: true },
                { label: 'Graduation Batch', req: '2025, 2026', actual: '2026', ok: true },
                { label: 'Mandatory Skills', req: 'Java, Spring Boot, PostgreSQL', actual: '3/3 Matched', ok: true },
                { label: 'Experience', req: '>= 1.5 yr(s)', actual: '1.0 yr(s)', ok: false },
              ].map((r) => (
                <div
                  key={r.label}
                  className="flex items-center justify-between rounded-lg border border-line bg-surface-subtle px-3.5 py-2.5 text-xs"
                >
                  <div className="flex items-center gap-2.5">
                    {r.ok ? (
                      <CheckCircle2 className="h-4 w-4 text-emerald-500" />
                    ) : (
                      <XCircle className="h-4 w-4 text-rose-500" />
                    )}
                    <span className="font-medium text-ink">{r.label}</span>
                  </div>
                  <div className="text-right font-mono text-[11px]">
                    <span className={r.ok ? 'text-emerald-600 dark:text-emerald-400' : 'text-rose-500'}>
                      {r.actual}
                    </span>
                    <span className="text-ink-muted"> / {r.req}</span>
                  </div>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </section>

      {/* Features Grid */}
      <section id="features" className="border-y border-line bg-surface py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="max-w-2xl">
            <p className="font-mono text-xs font-medium uppercase tracking-wider text-accent">
              Platform Architecture
            </p>
            <h2 className="mt-2 text-3xl font-semibold tracking-tight text-ink">
              Built like real enterprise SaaS software.
            </h2>
          </div>

          <div className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {[
              {
                icon: Lock,
                title: 'JWT + Refresh Rotation & RBAC',
                desc: 'BCrypt hashing, rotatable DB-backed refresh tokens, logout blacklisting, and strict ownership enforcement.',
              },
              {
                icon: FileSearch,
                title: 'Secure Resume Management',
                desc: 'Magic-byte inspection for PDF/DOCX uploads, UUID storage paths, and authorized-only downloads.',
              },
              {
                icon: Calendar,
                title: 'Full Lifecycle ATS & Interviews',
                desc: 'State-machine validated pipeline from Applied to Selected with immutable status history and round scheduling.',
              },
              {
                icon: BarChart3,
                title: 'Real-Time Placement Analytics',
                desc: 'Live database-backed charts covering placement rates, application funnels, and 6-month selection trends.',
              },
              {
                icon: ShieldCheck,
                title: 'Admin Governance & Audit Logs',
                desc: 'Recruiter verification queues, company approvals, content moderation reports, and immutable action logs.',
              },
              {
                icon: Sparkles,
                title: 'Redis Caching & Rate Limiting',
                desc: 'Cache-aside hot reads, per-IP request throttling, Flyway migrations, and Docker Compose orchestration.',
              },
            ].map((feat) => {
              const Icon = feat.icon;
              return (
                <div
                  key={feat.title}
                  className="rounded-xl border border-line bg-surface-subtle p-6 transition hover:border-line-strong"
                >
                  <div className="flex h-9 w-9 items-center justify-center rounded-lg border border-line bg-surface text-accent">
                    <Icon className="h-4 w-4" />
                  </div>
                  <h3 className="mt-4 text-sm font-semibold text-ink">{feat.title}</h3>
                  <p className="mt-1.5 text-xs leading-relaxed text-ink-secondary">{feat.desc}</p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* Role Workflows */}
      <section id="roles" className="mx-auto max-w-7xl px-4 py-20 sm:px-6 lg:px-8">
        <div className="grid gap-5 lg:grid-cols-3">
          {[
            {
              role: 'For Students',
              title: 'Build your profile. Apply with confidence.',
              points: [
                'Structured education, experience, skills & project portfolio',
                'Primary resume management with instant eligibility preview',
                'Live status history, interview schedule & notifications',
              ],
              cta: 'Join as Student',
              to: '/register?role=STUDENT',
            },
            {
              role: 'For Recruiters',
              title: 'Verify once. Hire top campus talent faster.',
              points: [
                'Publish role criteria including CGPA, batch & mandatory skills',
                'Filter candidate directory by skill, CGPA, degree & status',
                'Shortlist, schedule multi-round interviews & record feedback',
              ],
              cta: 'Join as Recruiter',
              to: '/register?role=RECRUITER',
            },
            {
              role: 'For Placement Cell',
              title: 'Govern every drive from one command center.',
              points: [
                'Approve recruiters and verify partner companies',
                'Monitor platform-wide applications and content reports',
                'Track placement trends and inspect full audit logs',
              ],
              cta: 'Sign in as Admin',
              to: '/login',
            },
          ].map((col) => (
            <Card key={col.role} className="flex flex-col justify-between p-6">
              <div>
                <Badge tone="neutral">{col.role}</Badge>
                <h3 className="mt-4 text-lg font-semibold text-ink">{col.title}</h3>
                <ul className="mt-4 space-y-2.5 text-xs text-ink-secondary">
                  {col.points.map((p) => (
                    <li key={p} className="flex items-start gap-2">
                      <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-accent" />
                      <span>{p}</span>
                    </li>
                  ))}
                </ul>
              </div>
              <Link to={col.to} className="mt-6 block">
                <Button variant="outline" className="w-full">
                  {col.cta}
                  <ArrowRight className="h-3.5 w-3.5" />
                </Button>
              </Link>
            </Card>
          ))}
        </div>
      </section>

      {/* Featured Open Jobs */}
      {featuredJobs && featuredJobs.length > 0 && (
        <section className="border-t border-line bg-surface py-20">
          <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
            <div className="flex items-end justify-between gap-4">
              <div>
                <p className="font-mono text-xs font-medium uppercase tracking-wider text-accent">
                  Live Openings
                </p>
                <h2 className="mt-2 text-2xl font-semibold tracking-tight text-ink">
                  Featured campus roles
                </h2>
              </div>
              <Link to="/jobs">
                <Button variant="outline" size="sm">
                  View all roles
                  <ArrowRight className="h-3.5 w-3.5" />
                </Button>
              </Link>
            </div>
            <div className="mt-8 grid gap-4 md:grid-cols-3">
              {featuredJobs.map((job) => (
                <Link key={job.id} to={`/jobs/${job.id}`}>
                  <Card className="h-full p-5 transition hover:border-accent/50">
                    <div className="flex items-start justify-between gap-2">
                      <span className="text-xs font-medium text-ink-muted">{job.companyName}</span>
                      <Badge tone="neutral">{formatEnumLabel(job.workMode)}</Badge>
                    </div>
                    <h3 className="mt-2 text-sm font-semibold text-ink">{job.title}</h3>
                    <p className="mt-1 text-xs text-ink-muted">{job.location}</p>
                    <p className="mt-3 font-mono text-xs font-medium text-accent-ink">
                      {formatSalaryRange(job.salaryMin, job.salaryMax, job.currency)}
                    </p>
                    <div className="mt-4 flex flex-wrap gap-1.5">
                      {job.requiredSkills.slice(0, 3).map((s) => (
                        <Badge key={s.skillId} tone="neutral">
                          {s.skillName}
                        </Badge>
                      ))}
                    </div>
                  </Card>
                </Link>
              ))}
            </div>
          </div>
        </section>
      )}

      <footer className="border-t border-line bg-surface-subtle py-10">
        <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-4 px-4 text-xs text-ink-muted sm:flex-row sm:px-6 lg:px-8">
          <p>© {new Date().getFullYear()} CareerConnect. Enterprise Job & Placement Management Platform.</p>
          <p className="font-mono">Spring Boot 3 • Java 21 • React • TypeScript • PostgreSQL • Redis</p>
        </div>
      </footer>
    </div>
  );
}
