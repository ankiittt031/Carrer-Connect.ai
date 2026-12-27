import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  CartesianGrid,
} from 'recharts';
import {
  ArrowRight,
  Bookmark,
  Briefcase,
  Calendar,
  CheckCircle2,
  FileText,
  Sparkles,
} from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Card, StatusBadge } from '../../components/ui/Primitives';
import { ErrorState, PageHeader, Skeleton, StatCard } from '../../components/ui/Feedback';
import { api } from '../../lib/api';
import { formatEnumLabel } from '../../lib/utils';
import type { ApiResponse, StudentAnalytics, StudentProfile } from '../../types/api';

export function StudentDashboard() {
  const { data: stats, isLoading, isError, refetch } = useQuery({
    queryKey: ['analytics', 'student'],
    queryFn: async () => (await api.get<ApiResponse<StudentAnalytics>>('/analytics/student')).data.data,
  });

  const { data: profile } = useQuery({
    queryKey: ['student', 'profile'],
    queryFn: async () => (await api.get<ApiResponse<StudentProfile>>('/students/me/profile')).data.data,
  });

  const chartData = stats
    ? Object.entries(stats.applicationsByStatus).map(([status, count]) => ({
        name: formatEnumLabel(status),
        count,
      }))
    : [];

  return (
    <AppShell>
      <PageHeader
        title="Student Dashboard"
        description="Track your placement readiness, active applications, and upcoming interviews."
        actions={
          <Link to="/jobs">
            <Button size="sm">
              Explore Jobs
              <ArrowRight className="h-3.5 w-3.5" />
            </Button>
          </Link>
        }
      />

      {isLoading ? (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-28" />)}
          </div>
          <Skeleton className="h-72" />
        </div>
      ) : isError || !stats ? (
        <ErrorState onRetry={() => refetch()} />
      ) : (
        <div className="space-y-6">
          {/* Profile completion banner */}
          {profile && profile.profileCompletion < 100 && (
            <Card className="flex flex-col justify-between gap-4 border-accent/25 bg-accent-soft/40 p-5 sm:flex-row sm:items-center">
              <div className="flex-1">
                <div className="flex items-center gap-2 text-sm font-semibold text-ink">
                  <Sparkles className="h-4 w-4 text-accent" />
                  Profile Strength: {profile.profileCompletion}%
                </div>
                <p className="mt-1 text-xs text-ink-secondary">
                  Complete your degree details, technical skills, projects, and upload a primary resume for accurate eligibility checks.
                </p>
                <div className="mt-3 h-1.5 w-full max-w-md overflow-hidden rounded-full bg-surface">
                  <div
                    className="h-full rounded-full bg-accent transition-all"
                    style={{ width: `${profile.profileCompletion}%` }}
                  />
                </div>
              </div>
              <Link to="/student/profile">
                <Button variant="outline" size="sm">Complete Profile</Button>
              </Link>
            </Card>
          )}

          {/* KPI Cards */}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard label="Applications Sent" value={stats.totalApplications} sublabel={`${stats.activeOpenJobs} open roles live`} icon={FileText} />
            <StatCard label="Shortlisted" value={stats.shortlisted} sublabel="Active in recruiter pipelines" icon={Briefcase} />
            <StatCard label="Upcoming Interviews" value={stats.upcomingInterviews} sublabel="Scheduled rounds" icon={Calendar} />
            <StatCard label="Offers / Selected" value={stats.selected} sublabel={`Status: ${formatEnumLabel(stats.placementStatus)}`} icon={CheckCircle2} />
          </div>

          {/* Analytics + Quick links */}
          <div className="grid gap-6 lg:grid-cols-3">
            <Card className="p-6 lg:col-span-2">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-sm font-semibold text-ink">Application Pipeline</h2>
                  <p className="text-xs text-ink-muted">Live breakdown by recruitment stage</p>
                </div>
                <StatusBadge status={stats.placementStatus} />
              </div>
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={chartData} margin={{ top: 8, right: 8, left: -20, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" vertical={false} />
                    <XAxis dataKey="name" tick={{ fontSize: 11, fill: 'var(--text-muted)' }} axisLine={false} tickLine={false} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: 'var(--text-muted)' }} axisLine={false} tickLine={false} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'var(--surface-elevated)',
                        border: '1px solid var(--border)',
                        borderRadius: '8px',
                        fontSize: '12px',
                        color: 'var(--text-primary)',
                      }}
                    />
                    <Bar dataKey="count" fill="var(--accent)" radius={[6, 6, 0, 0]} maxBarSize={42} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </Card>

            <Card className="flex flex-col justify-between p-6">
              <div>
                <h2 className="text-sm font-semibold text-ink">Quick Actions</h2>
                <div className="mt-4 space-y-2">
                  {[
                    { to: '/jobs', label: 'Browse open jobs', sub: `${stats.activeOpenJobs} active postings`, icon: Briefcase },
                    { to: '/student/bookmarks', label: 'Saved jobs', sub: `${stats.savedJobs} bookmarked`, icon: Bookmark },
                    { to: '/student/interviews', label: 'Interview schedule', sub: `${stats.upcomingInterviews} upcoming`, icon: Calendar },
                    { to: '/student/profile', label: 'Resumes & portfolio', sub: `${profile?.resumes.length ?? 0} uploaded`, icon: FileText },
                  ].map((item) => {
                    const Icon = item.icon;
                    return (
                      <Link
                        key={item.to}
                        to={item.to}
                        className="flex items-center justify-between rounded-lg border border-line bg-surface-subtle p-3 transition hover:border-accent/40 hover:bg-surface-hover"
                      >
                        <div className="flex items-center gap-3">
                          <Icon className="h-4 w-4 text-accent" />
                          <div>
                            <p className="text-xs font-medium text-ink">{item.label}</p>
                            <p className="text-[11px] text-ink-muted">{item.sub}</p>
                          </div>
                        </div>
                        <ArrowRight className="h-3.5 w-3.5 text-ink-muted" />
                      </Link>
                    );
                  })}
                </div>
              </div>
            </Card>
          </div>
        </div>
      )}
    </AppShell>
  );
}
