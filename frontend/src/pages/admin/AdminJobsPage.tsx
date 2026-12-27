import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Briefcase, ExternalLink, Trash2 } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input, Select } from '../../components/ui/Field';
import { Card } from '../../components/ui/Primitives';
import { ConfirmModal, EmptyState, ErrorState, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useDebounce } from '../../hooks/useDebounce';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { formatDate, formatSalaryRange } from '../../lib/utils';
import type { ApiResponse, JobStatus, JobSummary, PagedResponse } from '../../types/api';

export function AdminJobsPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [status, setStatus] = useState('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [deletingJob, setDeletingJob] = useState<JobSummary | null>(null);
  const debouncedQuery = useDebounce(query, 300);

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['admin', 'jobs', status, debouncedQuery, page],
    queryFn: async () => {
      const params: Record<string, unknown> = { page, size: 15 };
      if (status) params.status = status;
      if (debouncedQuery) params.query = debouncedQuery;
      return (await api.get<ApiResponse<PagedResponse<JobSummary>>>('/admin/jobs', { params })).data.data;
    },
  });

  const changeStatus = useMutation({
    mutationFn: async ({ id, newStatus }: { id: string; newStatus: JobStatus }) =>
      api.patch(`/jobs/${id}/status`, { status: newStatus }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['admin', 'jobs'] });
      qc.invalidateQueries({ queryKey: ['analytics', 'admin'] });
      toast.success('Job status updated');
    },
    onError: (err) => toast.error('Update failed', getErrorMessage(err)),
  });

  const deleteJob = useMutation({
    mutationFn: async (id: string) => api.delete(`/jobs/${id}`),
    onSuccess: () => {
      setDeletingJob(null);
      qc.invalidateQueries({ queryKey: ['admin', 'jobs'] });
      qc.invalidateQueries({ queryKey: ['analytics', 'admin'] });
      toast.success('Job posting deleted');
    },
    onError: (err) => toast.error('Delete failed', getErrorMessage(err)),
  });

  return (
    <AppShell>
      <PageHeader
        title="Job Moderation"
        description="Inspect, pause, close, or remove job postings across all verified and pending companies."
      />

      <Card className="mb-5 p-4">
        <div className="grid gap-3 sm:grid-cols-3">
          <Input
            placeholder="Search job title or company..."
            value={query}
            onChange={(e) => { setQuery(e.target.value); setPage(0); }}
          />
          <Select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="DRAFT">Draft</option>
            <option value="PAUSED">Paused</option>
            <option value="CLOSED">Closed</option>
            <option value="EXPIRED">Expired</option>
          </Select>
        </div>
      </Card>

      {isLoading ? (
        <Skeleton className="h-72" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState icon={Briefcase} title="No jobs match your filter" description="Adjust search or status filters to inspect postings." />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3">Role & Company</th>
                  <th className="px-5 py-3">Package</th>
                  <th className="px-5 py-3">Applicants</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Deadline</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((job) => (
                  <tr key={job.id} className="hover:bg-surface-hover">
                    <td className="px-5 py-4">
                      <p className="font-medium text-ink">{job.title}</p>
                      <p className="text-xs text-ink-muted">{job.companyName} • {job.location}</p>
                    </td>
                    <td className="px-5 py-4 font-mono text-xs text-ink-secondary">
                      {formatSalaryRange(job.salaryMin, job.salaryMax, job.currency)}
                    </td>
                    <td className="px-5 py-4 tabular-nums text-xs text-ink">{job.applicantsCount}</td>
                    <td className="px-5 py-4">
                      <select
                        value={job.status}
                        onChange={(e) => changeStatus.mutate({ id: job.id, newStatus: e.target.value as JobStatus })}
                        className="rounded-md border border-line bg-surface px-2 py-1 text-xs text-ink"
                      >
                        <option value="DRAFT">Draft</option>
                        <option value="ACTIVE">Active</option>
                        <option value="PAUSED">Paused</option>
                        <option value="CLOSED">Closed</option>
                        <option value="EXPIRED">Expired</option>
                      </select>
                    </td>
                    <td className="px-5 py-4 text-xs text-ink-muted">{formatDate(job.applicationDeadline)}</td>
                    <td className="px-5 py-4">
                      <div className="flex justify-end gap-1.5">
                        <Link to={`/jobs/${job.id}`}>
                          <Button variant="outline" size="sm">
                            <ExternalLink className="h-3.5 w-3.5" /> View
                          </Button>
                        </Link>
                        <Button variant="ghost" size="sm" onClick={() => setDeletingJob(job)} aria-label="Delete job">
                          <Trash2 className="h-3.5 w-3.5 text-rose-500" />
                        </Button>
                      </div>
                    </td>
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

      <ConfirmModal
        open={!!deletingJob}
        onClose={() => setDeletingJob(null)}
        onConfirm={() => deletingJob && deleteJob.mutate(deletingJob.id)}
        title="Delete Job Posting"
        description={`Permanently remove "${deletingJob?.title}" and all associated applications? This action cannot be undone.`}
        confirmLabel="Delete Job"
        loading={deleteJob.isPending}
      />
    </AppShell>
  );
}
