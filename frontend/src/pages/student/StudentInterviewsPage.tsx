import { useQuery } from '@tanstack/react-query';
import { Calendar, Clock, ExternalLink, MapPin } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Badge, Card, StatusBadge } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, PageHeader, Skeleton } from '../../components/ui/Feedback';
import { api } from '../../lib/api';
import { formatDateTime, formatEnumLabel } from '../../lib/utils';
import type { ApiResponse, Interview } from '../../types/api';

export function StudentInterviewsPage() {
  const { data: interviews = [], isLoading, isError, refetch } = useQuery({
    queryKey: ['interviews', 'me'],
    queryFn: async () => (await api.get<ApiResponse<Interview[]>>('/interviews/me')).data.data,
  });

  return (
    <AppShell>
      <PageHeader title="Interview Schedule" description="Upcoming and past interview rounds across your applications." />
      {isLoading ? (
        <Skeleton className="h-64" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : interviews.length === 0 ? (
        <EmptyState
          icon={Calendar}
          title="No interviews scheduled yet"
          description="When recruiters schedule interview rounds, meeting links and details will appear here."
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {interviews.map((item) => (
            <Card key={item.id} className="p-5">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <p className="text-xs font-medium text-accent">{item.companyName}</p>
                  <h3 className="mt-0.5 text-sm font-semibold text-ink">{item.roundName}</h3>
                  <p className="text-xs text-ink-muted">{item.jobTitle}</p>
                </div>
                <StatusBadge status={item.status} />
              </div>
              <div className="mt-4 flex flex-wrap gap-3 text-xs text-ink-secondary">
                <span className="flex items-center gap-1.5"><Calendar className="h-3.5 w-3.5 text-ink-muted" />{formatDateTime(item.scheduledAt)}</span>
                <span className="flex items-center gap-1.5"><Clock className="h-3.5 w-3.5 text-ink-muted" />{item.durationMinutes} min</span>
                <Badge tone="neutral">{formatEnumLabel(item.interviewType)}</Badge>
              </div>
              {item.location && (
                <p className="mt-2 flex items-center gap-1.5 text-xs text-ink-muted"><MapPin className="h-3.5 w-3.5" />{item.location}</p>
              )}
              {item.meetingLink && (
                <a
                  href={item.meetingLink}
                  target="_blank"
                  rel="noreferrer"
                  className="mt-3 inline-flex items-center gap-1.5 rounded-lg border border-line bg-surface-subtle px-3 py-1.5 text-xs font-medium text-accent hover:bg-surface-hover"
                >
                  Join Interview <ExternalLink className="h-3 w-3" />
                </a>
              )}
              {item.feedback && (
                <div className="mt-3 rounded-lg bg-surface-subtle p-3 text-xs text-ink-secondary">
                  <strong className="text-ink">Feedback:</strong> {item.feedback}
                </div>
              )}
            </Card>
          ))}
        </div>
      )}
    </AppShell>
  );
}
