import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { FileText, History } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Badge, Card, StatusBadge } from '../../components/ui/Primitives';
import { ConfirmModal, EmptyState, ErrorState, Modal, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { formatDate, formatDateTime, formatEnumLabel } from '../../lib/utils';
import type { ApiResponse, ApplicationItem, PagedResponse, StatusHistory } from '../../types/api';

export function StudentApplicationsPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [page, setPage] = useState(0);
  const [historyApp, setHistoryApp] = useState<ApplicationItem | null>(null);
  const [withdrawApp, setWithdrawApp] = useState<ApplicationItem | null>(null);

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['applications', 'me', page],
    queryFn: async () =>
      (await api.get<ApiResponse<PagedResponse<ApplicationItem>>>('/applications/me', { params: { page, size: 15 } })).data.data,
  });

  const { data: history = [], isLoading: historyLoading } = useQuery({
    queryKey: ['applications', historyApp?.id, 'history'],
    queryFn: async () =>
      (await api.get<ApiResponse<StatusHistory[]>>(`/applications/${historyApp!.id}/history`)).data.data,
    enabled: !!historyApp,
  });

  const withdraw = useMutation({
    mutationFn: async (id: string) => api.patch(`/applications/${id}/withdraw`, { reason: 'Withdrawn by student' }),
    onSuccess: () => {
      setWithdrawApp(null);
      qc.invalidateQueries({ queryKey: ['applications'] });
      qc.invalidateQueries({ queryKey: ['analytics', 'student'] });
      toast.success('Application withdrawn');
    },
    onError: (err) => toast.error('Cannot withdraw', getErrorMessage(err)),
  });

  return (
    <AppShell>
      <PageHeader
        title="My Applications"
        description="Track every submission through the hiring lifecycle with full timestamped history."
      />

      {isLoading ? (
        <Skeleton className="h-72" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          icon={FileText}
          title="No applications yet"
          description="Explore active campus roles and submit your first application."
          action={<Link to="/jobs"><Button size="sm">Browse Jobs</Button></Link>}
        />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3">Role & Company</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Eligibility</th>
                  <th className="px-5 py-3">Applied</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((app) => (
                  <tr key={app.id} className="transition hover:bg-surface-hover">
                    <td className="px-5 py-4">
                      <Link to={`/jobs/${app.jobId}`} className="font-medium text-ink hover:text-accent">
                        {app.jobTitle}
                      </Link>
                      <p className="text-xs text-ink-muted">{app.companyName} • {app.jobLocation}</p>
                    </td>
                    <td className="px-5 py-4"><StatusBadge status={app.status} /></td>
                    <td className="px-5 py-4">
                      <Badge tone={app.eligibilityPassed ? 'success' : 'warning'}>
                        {app.eligibilityScore}% {app.eligibilityPassed ? 'Eligible' : 'Review'}
                      </Badge>
                    </td>
                    <td className="px-5 py-4 text-xs text-ink-muted tabular-nums">{formatDate(app.appliedAt)}</td>
                    <td className="px-5 py-4">
                      <div className="flex justify-end gap-2">
                        <Button variant="outline" size="sm" onClick={() => setHistoryApp(app)}>
                          <History className="h-3.5 w-3.5" /> History
                        </Button>
                        {app.allowedNextStatuses.includes('WITHDRAWN') && (
                          <Button variant="ghost" size="sm" className="text-rose-500" onClick={() => setWithdrawApp(app)}>
                            Withdraw
                          </Button>
                        )}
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

      <Modal
        open={!!historyApp}
        onClose={() => setHistoryApp(null)}
        title="Application Status Timeline"
        description={historyApp ? `${historyApp.jobTitle} — ${historyApp.companyName}` : undefined}
      >
        {historyLoading ? (
          <Skeleton className="h-32" />
        ) : (
          <div className="space-y-4">
            {history.map((h) => (
              <div key={h.id} className="flex gap-3 border-l-2 border-accent/40 pl-4">
                <div>
                  <p className="text-xs font-semibold text-ink">
                    {h.fromStatus ? `${formatEnumLabel(h.fromStatus)} → ` : ''}
                    {formatEnumLabel(h.toStatus)}
                  </p>
                  <p className="text-[11px] text-ink-muted">{formatDateTime(h.changedAt)} • {h.changedByName}</p>
                  {h.note && <p className="mt-1 text-xs text-ink-secondary">{h.note}</p>}
                </div>
              </div>
            ))}
          </div>
        )}
      </Modal>
      <ConfirmModal
        open={!!withdrawApp}
        onClose={() => setWithdrawApp(null)}
        onConfirm={() => withdrawApp && withdraw.mutate(withdrawApp.id)}
        title="Withdraw Application"
        description={`Withdraw your application for "${withdrawApp?.jobTitle}"? This status is final and cannot be reversed.`}
        confirmLabel="Withdraw"
        loading={withdraw.isPending}
      />
    </AppShell>
  );
}
