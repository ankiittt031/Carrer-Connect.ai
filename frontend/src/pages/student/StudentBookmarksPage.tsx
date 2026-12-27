import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Bookmark, MapPin, Trash2 } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Badge, Card } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, PageHeader, Skeleton } from '../../components/ui/Feedback';
import { api } from '../../lib/api';
import { formatEnumLabel, formatSalaryRange } from '../../lib/utils';
import type { ApiResponse, JobSummary, PagedResponse } from '../../types/api';

export function StudentBookmarksPage() {
  const qc = useQueryClient();
  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['bookmarks', 'me'],
    queryFn: async () =>
      (await api.get<ApiResponse<PagedResponse<JobSummary>>>('/students/me/bookmarks')).data.data,
  });

  const remove = useMutation({
    mutationFn: async (jobId: string) => api.delete(`/jobs/${jobId}/bookmark`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['bookmarks'] }),
  });

  return (
    <AppShell>
      <PageHeader title="Saved Jobs" description="Roles you bookmarked to review and apply later." />
      {isLoading ? (
        <Skeleton className="h-64" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          icon={Bookmark}
          title="No saved jobs"
          description="Bookmark interesting roles while browsing to compare eligibility criteria."
          action={<Link to="/jobs"><Button size="sm">Browse Jobs</Button></Link>}
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {data.content.map((job) => (
            <Card key={job.id} className="flex flex-col justify-between p-5">
              <div>
                <div className="flex items-start justify-between gap-2">
                  <span className="text-xs font-medium text-ink-muted">{job.companyName}</span>
                  <button onClick={() => remove.mutate(job.id)} className="text-ink-muted hover:text-rose-500">
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
                <Link to={`/jobs/${job.id}`} className="mt-2 block text-sm font-semibold text-ink hover:text-accent">
                  {job.title}
                </Link>
                <p className="mt-1 flex items-center gap-1 text-xs text-ink-muted"><MapPin className="h-3 w-3" />{job.location}</p>
                <p className="mt-2 font-mono text-xs font-medium text-accent-ink">{formatSalaryRange(job.salaryMin, job.salaryMax, job.currency)}</p>
              </div>
              <div className="mt-4 flex items-center justify-between border-t border-line pt-3">
                <Badge tone="neutral">{formatEnumLabel(job.workMode)}</Badge>
                {job.applied ? <Badge tone="success">Applied</Badge> : <Link to={`/jobs/${job.id}`} className="text-xs font-medium text-accent hover:underline">View →</Link>}
              </div>
            </Card>
          ))}
        </div>
      )}
    </AppShell>
  );
}
