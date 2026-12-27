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
import { Briefcase, Calendar, CheckCircle2, Plus, ShieldAlert, Users } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Card, StatusBadge } from '../../components/ui/Primitives';
import { ErrorState, PageHeader, Skeleton, StatCard } from '../../components/ui/Feedback';
import { api } from '../../lib/api';
import { formatEnumLabel } from '../../lib/utils';
import type { ApiResponse, RecruiterAnalytics } from '../../types/api';

export function RecruiterDashboard() {
  const { data: stats, isLoading, isError, refetch } = useQuery({
    queryKey: ['analytics', 'recruiter'],
    queryFn: async () => (await api.get<ApiResponse<RecruiterAnalytics>>('/analytics/recruiter')).data.data,
  });

  const funnelData = stats
    ? Object.entries(stats.pipelineFunnel).map(([status, count]) => ({
        stage: formatEnumLabel(status),
        count,
      }))
    : [];

  return (
    <AppShell>
      <PageHeader
        title="Recruiter Dashboard"
        description="Manage job postings, review applicants, and run structured campus interview pipelines."
        actions={
          <Link to="/recruiter/jobs/new">
            <Button size="sm" disabled={stats?.verificationStatus !== 'VERIFIED'}>
              <Plus className="h-3.5 w-3.5" />
              Post New Job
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
          {stats.verificationStatus !== 'VERIFIED' && (
            <Card className="flex items-start gap-3 border-amber-500/30 bg-amber-500/10 p-4 text-xs text-amber-700 dark:text-amber-400">
              <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0" />
              <div>
                <p className="font-semibold">Account Status: {formatEnumLabel(stats.verificationStatus)}</p>
                <p className="mt-0.5 opacity-90">
                  Once the university placement cell verifies your account, you&apos;ll be able to publish job postings and search the candidate directory.
                </p>
              </div>
            </Card>
          )}

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard label="Active Jobs" value={stats.activeJobs} sublabel={`${stats.totalJobs} total postings`} icon={Briefcase} />
            <StatCard label="Total Applicants" value={stats.totalApplicants} sublabel="Across all your roles" icon={Users} />
            <StatCard label="Shortlisted" value={stats.shortlisted} sublabel="Ready for interviews" icon={CheckCircle2} />
            <StatCard label="Upcoming Interviews" value={stats.upcomingInterviews} sublabel={`${stats.selected} selected overall`} icon={Calendar} />
          </div>

          <Card className="p-6">
            <div className="mb-4 flex items-center justify-between">
              <div>
                <h2 className="text-sm font-semibold text-ink">Hiring Pipeline Funnel</h2>
                <p className="text-xs text-ink-muted">Live candidate counts across recruitment stages</p>
              </div>
              <StatusBadge status={stats.verificationStatus} />
            </div>
            <div className="h-72 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={funnelData} margin={{ top: 8, right: 8, left: -20, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" vertical={false} />
                  <XAxis dataKey="stage" tick={{ fontSize: 11, fill: 'var(--text-muted)' }} axisLine={false} tickLine={false} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: 'var(--text-muted)' }} axisLine={false} tickLine={false} />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: 'var(--surface-elevated)',
                      border: '1px solid var(--border)',
                      borderRadius: '8px',
                      fontSize: '12px',
                    }}
                  />
                  <Bar dataKey="count" fill="var(--accent)" radius={[6, 6, 0, 0]} maxBarSize={44} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </Card>
        </div>
      )}
    </AppShell>
  );
}
