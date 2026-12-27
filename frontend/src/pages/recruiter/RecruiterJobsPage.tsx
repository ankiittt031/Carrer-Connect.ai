import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Briefcase, Pencil, Plus, Trash2, Users } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Card, StatusBadge } from '../../components/ui/Primitives';
import { ConfirmModal, EmptyState, ErrorState, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { formatDate, formatSalaryRange } from '../../lib/utils';
import type { ApiResponse, JobStatus, JobSummary, PagedResponse } from '../../types/api';

export function RecruiterJobsPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [page, setPage] = useState(0);
  const [confirmDelete, setConfirmDelete] = useState<JobSummary | null>(null);

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['recruiter', 'jobs', page],
    queryFn: async () =>
      (await api.get<ApiResponse<PagedResponse<JobSummary>>>('/recruiters/me/jobs', { params: { page, size: 15 } })).data.data,
  });

  const updateStatus = useMutation({
    mutationFn: async ({ id, status }: { id: string; status: JobStatus }) =>
      api.patch(`/jobs/${id}/status`, { status }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['recruiter', 'jobs'] });
      toast.success('Job status updated');
    },
    onError: (err) => toast.error('Update failed', getErrorMessage(err)),
  });

  const deleteJob = useMutation({
    mutationFn: async (id: string) => api.delete(`/jobs/${id}`),
    onSuccess: () => {
      setConfirmDelete(null);
      qc.invalidateQueries({ queryKey: ['recruiter', 'jobs'] });
      toast.success('Job deleted');
    },
    onError: (err) => toast.error('Delete failed', getErrorMessage(err)),
  });

  return (
    <AppShell>
      <PageHeader
        title="Job Postings"
        description="Create, pause, close, and review applicants for your campus roles."
        actions={
          <Link to="/recruiter/jobs/new">
            <Button size="sm"><Plus className="h-3.5 w-3.5" /> New Job Posting</Button>
          </Link>
        }
      />

      {isLoading ? (
        <Skeleton className="h-72" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          icon={Briefcase}
          title="No job postings yet"
          description="Publish your first campus role with eligibility requirements and required skills."
          action={<Link to="/recruiter/jobs/new"><Button size="sm">Create Job</Button></Link>}
        />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3">Title</th>
                  <th className="px-5 py-3">Package</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Applicants</th>
                  <th className="px-5 py-3">Deadline</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((job) => (
                  <tr key={job.id} className="hover:bg-surface-hover">
                    <td className="px-5 py-4">
                      <p className="font-medium text-ink">{job.title}</p>
                      <p className="text-xs text-ink-muted">{job.location} • Min CGPA {job.minCgpa}</p>
                    </td>
                    <td className="px-5 py-4 font-mono text-xs text-ink-secondary">
                      {formatSalaryRange(job.salaryMin, job.salaryMax, job.currency)}
                    </td>
                    <td className="px-5 py-4">
                      <select
                        value={job.status}
                        onChange={(e) => updateStatus.mutate({ id: job.id, status: e.target.value as JobStatus })}
                        className="rounded-md border border-line bg-surface px-2 py-1 text-xs text-ink"
                      >
                        <option value="DRAFT">Draft</option>
                        <option value="ACTIVE">Active</option>
                        <option value="PAUSED">Paused</option>
                        <option value="CLOSED">Closed</option>
                      </select>
                    </td>
                    <td className="px-5 py-4">
                      <Link to={`/recruiter/jobs/${job.id}/applicants`} className="inline-flex items-center gap-1.5 text-xs font-medium text-accent hover:underline">
                        <Users className="h-3.5 w-3.5" />
                        {job.applicantsCount}
                      </Link>
                    </td>
                    <td className="px-5 py-4 text-xs text-ink-muted">{formatDate(job.applicationDeadline)}</td>
                    <td className="px-5 py-4">
                      <div className="flex justify-end gap-1.5">
                        <Link to={`/recruiter/jobs/${job.id}/applicants`}>
                          <Button variant="outline" size="sm">Applicants</Button>
                        </Link>
                        <Link to={`/recruiter/jobs/${job.id}/edit`}>
                          <Button variant="ghost" size="sm"><Pencil className="h-3.5 w-3.5" /></Button>
                        </Link>
                        <Button variant="ghost" size="sm" onClick={() => setConfirmDelete(job)} aria-label="Delete job">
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
        open={!!confirmDelete}
        onClose={() => setConfirmDelete(null)}
        onConfirm={() => confirmDelete && deleteJob.mutate(confirmDelete.id)}
        title="Delete Job Posting"
        description={`Are you sure you want to delete "${confirmDelete?.title}"? Existing applications for this job will also be removed.`}
        confirmLabel="Delete"
        loading={deleteJob.isPending}
      />
    </AppShell>
  );
}
