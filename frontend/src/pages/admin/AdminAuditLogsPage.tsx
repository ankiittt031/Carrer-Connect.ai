import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { AppShell } from '../../components/layout/AppShell';
import { Input } from '../../components/ui/Field';
import { Badge, Card } from '../../components/ui/Primitives';
import { ErrorState, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useDebounce } from '../../hooks/useDebounce';
import { api } from '../../lib/api';
import { formatDateTime } from '../../lib/utils';
import type { ApiResponse, AuditLogItem, PagedResponse } from '../../types/api';

export function AdminAuditLogsPage() {
  const [action, setAction] = useState('');
  const [actorEmail, setActorEmail] = useState('');
  const [page, setPage] = useState(0);
  const dAction = useDebounce(action, 300);
  const dEmail = useDebounce(actorEmail, 300);

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['admin', 'audit-logs', dAction, dEmail, page],
    queryFn: async () => {
      const params: Record<string, unknown> = { page, size: 25 };
      if (dAction) params.action = dAction;
      if (dEmail) params.actorEmail = dEmail;
      return (await api.get<ApiResponse<PagedResponse<AuditLogItem>>>('/admin/audit-logs', { params })).data.data;
    },
  });

  return (
    <AppShell>
      <PageHeader title="Audit Logs" description="Immutable log of security, verification, application, and moderation events." />
      <Card className="mb-5 p-4">
        <div className="grid gap-3 sm:grid-cols-2">
          <Input placeholder="Filter by action (e.g. LOGIN, JOB_CREATED)..." value={action} onChange={(e) => { setAction(e.target.value); setPage(0); }} />
          <Input placeholder="Filter by actor email..." value={actorEmail} onChange={(e) => { setActorEmail(e.target.value); setPage(0); }} />
        </div>
      </Card>
      {isLoading ? (
        <Skeleton className="h-72" />
      ) : isError || !data ? (
        <ErrorState onRetry={() => refetch()} />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-4 py-3">Timestamp</th>
                  <th className="px-4 py-3">Actor</th>
                  <th className="px-4 py-3">Action</th>
                  <th className="px-4 py-3">Entity</th>
                  <th className="px-4 py-3">Metadata</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((log) => (
                  <tr key={log.id} className="hover:bg-surface-hover">
                    <td className="px-4 py-3 font-mono text-ink-muted whitespace-nowrap">{formatDateTime(log.createdAt)}</td>
                    <td className="px-4 py-3">
                      <p className="font-medium text-ink">{log.actorEmail}</p>
                      <p className="text-[10px] text-ink-muted">{log.actorRole}</p>
                    </td>
                    <td className="px-4 py-3"><Badge tone="neutral">{log.action}</Badge></td>
                    <td className="px-4 py-3 text-ink-secondary">{log.entityType}</td>
                    <td className="px-4 py-3 font-mono text-[11px] text-ink-muted max-w-xs truncate">{log.metadata || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-4 pb-4">
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        </Card>
      )}
    </AppShell>
  );
}
