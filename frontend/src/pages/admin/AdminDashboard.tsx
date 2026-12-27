import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  AreaChart,
  Area,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  CartesianGrid,
  Legend,
} from 'recharts';
import { Briefcase, Building2, CheckCircle2, Flag, UserCheck, Users } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Card } from '../../components/ui/Primitives';
import { ErrorState, PageHeader, Skeleton, StatCard } from '../../components/ui/Feedback';
import { api } from '../../lib/api';
import { formatEnumLabel } from '../../lib/utils';
import type { AdminAnalytics, ApiResponse } from '../../types/api';

export function AdminDashboard() {
  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['analytics', 'admin'],
    queryFn: async () => (await api.get<ApiResponse<AdminAnalytics>>('/analytics/admin')).data.data,
  });

  const statusData = data
    ? Object.entries(data.applicationsByStatus).map(([status, count]) => ({
        status: formatEnumLabel(status),
        count,
      }))
    : [];

  return (
    <AppShell>
      <PageHeader
        title="Placement Cell Analytics"
        description="Real-time university placement metrics, recruiter verification queue, and hiring trends."
        actions={
          <div className="flex gap-2">
            <Link to="/admin/recruiters">
              <Button variant="outline" size="sm">
                <UserCheck className="h-3.5 w-3.5" />
                Pending Recruiters ({data?.pendingRecruiters ?? 0})
              </Button>
            </Link>
            <Link to="/admin/reports">
              <Button variant="outline" size="sm">
                <Flag className="h-3.5 w-3.5" />
                Open Reports ({data?.openReports ?? 0})
              </Button>
            </Link>
          </div>
        }
      />

      {isLoading ? (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-28" />)}
          </div>
          <Skeleton className="h-80" />
        </div>
      ) : isError || !data ? (
        <ErrorState onRetry={() => refetch()} />
      ) : (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard
              label="Registered Students"
              value={data.totalStudents}
              sublabel={`${data.placedStudents} placed (${data.placementRatePercent}%)`}
              icon={Users}
            />
            <StatCard
              label="Verified Recruiters"
              value={data.activeRecruiters}
              sublabel={`${data.pendingRecruiters} awaiting approval`}
              icon={Building2}
            />
            <StatCard
              label="Active Job Postings"
              value={data.activeJobs}
              sublabel={`${data.totalJobs} total • ${data.verifiedCompanies} verified firms`}
              icon={Briefcase}
            />
            <StatCard
              label="Selections / Offers"
              value={data.selectedApplications}
              sublabel={`${data.totalApplications} total applications`}
              icon={CheckCircle2}
            />
          </div>

          <div className="grid gap-6 lg:grid-cols-5">
            <Card className="p-6 lg:col-span-3">
              <div className="mb-4">
                <h2 className="text-sm font-semibold text-ink">6-Month Placement Trends</h2>
                <p className="text-xs text-ink-muted">Applications, shortlisted candidates, and selections over time</p>
              </div>
              <div className="h-72 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={data.monthlyTrends} margin={{ top: 8, right: 8, left: -20, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" vertical={false} />
                    <XAxis dataKey="month" tick={{ fontSize: 11, fill: 'var(--text-muted)' }} axisLine={false} tickLine={false} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: 'var(--text-muted)' }} axisLine={false} tickLine={false} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'var(--surface-elevated)',
                        border: '1px solid var(--border)',
                        borderRadius: '8px',
                        fontSize: '12px',
                      }}
                    />
                    <Legend wrapperStyle={{ fontSize: '11px' }} />
                    <Area type="monotone" dataKey="applications" name="Applications" stroke="#6366f1" fill="#6366f1" fillOpacity={0.14} strokeWidth={2} />
                    <Area type="monotone" dataKey="shortlisted" name="Shortlisted" stroke="#0ea5e9" fill="#0ea5e9" fillOpacity={0.1} strokeWidth={2} />
                    <Area type="monotone" dataKey="selected" name="Selected" stroke="#10b981" fill="#10b981" fillOpacity={0.14} strokeWidth={2} />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </Card>

            <Card className="p-6 lg:col-span-2">
              <div className="mb-4">
                <h2 className="text-sm font-semibold text-ink">Application Status Split</h2>
                <p className="text-xs text-ink-muted">Distribution across lifecycle stages</p>
              </div>
              <div className="h-72 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={statusData} layout="vertical" margin={{ top: 4, right: 12, left: 20, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" horizontal={false} />
                    <XAxis type="number" allowDecimals={false} tick={{ fontSize: 11, fill: 'var(--text-muted)' }} axisLine={false} tickLine={false} />
                    <YAxis type="category" dataKey="status" width={105} tick={{ fontSize: 10, fill: 'var(--text-muted)' }} axisLine={false} tickLine={false} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'var(--surface-elevated)',
                        border: '1px solid var(--border)',
                        borderRadius: '8px',
                        fontSize: '12px',
                      }}
                    />
                    <Bar dataKey="count" fill="var(--accent)" radius={[0, 6, 6, 0]} barSize={18} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </Card>
          </div>
        </div>
      )}
    </AppShell>
  );
}
