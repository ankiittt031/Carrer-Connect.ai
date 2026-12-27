import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { AppShell } from '../../components/layout/AppShell';
import { Input, Select } from '../../components/ui/Field';
import { Badge, Card, StatusBadge } from '../../components/ui/Primitives';
import { ErrorState, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useDebounce } from '../../hooks/useDebounce';
import { api } from '../../lib/api';
import { formatDate } from '../../lib/utils';
import type { AdminApplicationRow, ApiResponse, PagedResponse } from '../../types/api';

export function AdminApplicationsPage() {
  const [status, setStatus] = useState('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const debouncedQuery = useDebounce(query, 300);

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['admin', 'applications', status, debouncedQuery, page],
    queryFn: async () => {
      const params: Record<string, unknown> = { page, size: 20 };
      if (status) params.status = status;
      if (debouncedQuery) params.query = debouncedQuery;
      return (await api.get<ApiResponse<PagedResponse<AdminApplicationRow>>>('/admin/applications', { params })).data.data;
    },
  });

  return (
    <AppShell>
      <PageHeader title="Application Monitoring" description="Monitor every student application across all campus drives." />
      <Card className="mb-5 p-4">
        <div className="grid gap-3 sm:grid-cols-3">
          <Input placeholder="Search student, role, or company..." value={query} onChange={(e) => { setQuery(e.target.value); setPage(0); }} />
          <Select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
            <option value="">All Statuses</option>
            <option value="APPLIED">Applied</option>
            <option value="UNDER_REVIEW">Under Review</option>
            <option value="SHORTLISTED">Shortlisted</option>
            <option value="INTERVIEW_SCHEDULED">Interview Scheduled</option>
            <option value="SELECTED">Selected</option>
            <option value="REJECTED">Rejected</option>
            <option value="WITHDRAWN">Withdrawn</option>
          </Select>
        </div>
      </Card>
      {isLoading ? (
        <Skeleton className="h-72" />
      ) : isError || !data ? (
        <ErrorState onRetry={() => refetch()} />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3">Student</th>
                  <th className="px-5 py-3">Role & Company</th>
                  <th className="px-5 py-3">Eligibility</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Applied</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((a) => (
                  <tr key={a.id} className="hover:bg-surface-hover">
                    <td className="px-5 py-3.5">
                      <p className="font-medium text-ink">{a.studentName}</p>
                      <p className="text-xs text-ink-muted">{a.studentEmail}</p>
                    </td>
                    <td className="px-5 py-3.5">
                      <p className="text-xs font-medium text-ink">{a.jobTitle}</p>
                      <p className="text-[11px] text-ink-muted">{a.companyName}</p>
                    </td>
                    <td className="px-5 py-3.5">
                      <Badge tone={a.eligibilityPassed ? 'success' : 'warning'}>{a.eligibilityScore}%</Badge>
                    </td>
                    <td className="px-5 py-3.5"><StatusBadge status={a.status} /></td>
                    <td className="px-5 py-3.5 text-xs text-ink-muted">{formatDate(a.appliedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-5 pb-4">
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        </Card>
      )}
    </AppShell>
  );
}
