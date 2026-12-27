import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Bell, CheckCheck, Circle } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Card } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { api } from '../../lib/api';
import { cn, relativeTime } from '../../lib/utils';
import type { ApiResponse, NotificationItem, PagedResponse } from '../../types/api';

export function NotificationsPage() {
  const qc = useQueryClient();
  const [page, setPage] = useState(0);

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['notifications', page],
    queryFn: async () =>
      (await api.get<ApiResponse<PagedResponse<NotificationItem>>>('/notifications', { params: { page, size: 20 } })).data.data,
  });

  const markRead = useMutation({
    mutationFn: async (id: string) => api.patch(`/notifications/${id}/read`),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  const markAllRead = useMutation({
    mutationFn: async () => api.patch('/notifications/read-all'),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  return (
    <AppShell>
      <PageHeader
        title="Notifications"
        description="Real-time updates on your applications, interviews, and verification status."
        actions={
          <Button variant="outline" size="sm" loading={markAllRead.isPending} onClick={() => markAllRead.mutate()}>
            <CheckCheck className="h-3.5 w-3.5" />
            Mark all read
          </Button>
        }
      />

      {isLoading ? (
        <div className="space-y-3">
          {Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-20" />)}
        </div>
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          icon={Bell}
          title="You're all caught up"
          description="Notifications about application status changes and scheduled interviews will appear here."
        />
      ) : (
        <Card className="divide-y divide-line overflow-hidden">
          {data.content.map((n) => (
            <div
              key={n.id}
              onClick={() => !n.read && markRead.mutate(n.id)}
              className={cn(
                'flex cursor-pointer items-start justify-between gap-4 p-4 transition hover:bg-surface-hover',
                !n.read && 'bg-accent-soft/40'
              )}
            >
              <div className="flex items-start gap-3">
                <span className="mt-1.5">
                  {n.read ? (
                    <span className="block h-2 w-2 rounded-full bg-line-strong" />
                  ) : (
                    <Circle className="h-2 w-2 fill-accent text-accent" />
                  )}
                </span>
                <div>
                  <p className="text-sm font-medium text-ink">{n.title}</p>
                  <p className="mt-0.5 text-xs text-ink-secondary">{n.message}</p>
                  {n.actionUrl && (
                    <Link
                      to={n.actionUrl}
                      className="mt-1.5 inline-block text-xs font-medium text-accent hover:underline"
                      onClick={(e) => e.stopPropagation()}
                    >
                      View details →
                    </Link>
                  )}
                </div>
              </div>
              <span className="shrink-0 text-[11px] text-ink-muted">{relativeTime(n.createdAt)}</span>
            </div>
          ))}
        </Card>
      )}
      {data && (
        <div className="mt-4">
          <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
        </div>
      )}
    </AppShell>
  );
}
