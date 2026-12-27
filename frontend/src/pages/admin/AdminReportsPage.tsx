import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Flag } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Select, Textarea } from '../../components/ui/Field';
import { Badge, Card, StatusBadge } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, Modal, PageHeader, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { formatDateTime } from '../../lib/utils';
import type { ApiResponse, ContentReport, PagedResponse, ReportStatus } from '../../types/api';

export function AdminReportsPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [selected, setSelected] = useState<ContentReport | null>(null);
  const [newStatus, setNewStatus] = useState<ReportStatus>('RESOLVED');
  const [note, setNote] = useState('');

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['admin', 'reports'],
    queryFn: async () =>
      (await api.get<ApiResponse<PagedResponse<ContentReport>>>('/admin/reports')).data.data,
  });

  const resolve = useMutation({
    mutationFn: async () =>
      api.patch(`/admin/reports/${selected!.id}`, { status: newStatus, resolutionNote: note }),
    onSuccess: () => {
      setSelected(null);
      setNote('');
      qc.invalidateQueries({ queryKey: ['admin', 'reports'] });
      qc.invalidateQueries({ queryKey: ['analytics', 'admin'] });
      toast.success('Report updated');
    },
    onError: (err) => toast.error('Action failed', getErrorMessage(err)),
  });

  return (
    <AppShell>
      <PageHeader title="Content Reports" description="Review flagged job postings, companies, or user accounts." />
      {isLoading ? (
        <Skeleton className="h-64" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState icon={Flag} title="No reported content" description="All platform listings are currently clear." />
      ) : (
        <div className="space-y-3">
          {data.content.map((r) => (
            <Card key={r.id} className="p-5">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <Badge tone="neutral">{r.targetType}</Badge>
                    <StatusBadge status={r.status} />
                  </div>
                  <h3 className="mt-2 text-sm font-semibold text-ink">{r.reason}</h3>
                  {r.description && <p className="mt-1 text-xs text-ink-secondary">{r.description}</p>}
                  <p className="mt-2 text-[11px] text-ink-muted">
                    Reported by {r.reporterName} ({r.reporterEmail}) • {formatDateTime(r.createdAt)}
                  </p>
                </div>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => { setSelected(r); setNewStatus('RESOLVED'); setNote(r.resolutionNote || ''); }}
                >
                  Moderate
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal open={!!selected} onClose={() => setSelected(null)} title="Moderate Content Report">
        <div className="space-y-3">
          <Select label="Resolution Status" value={newStatus} onChange={(e) => setNewStatus(e.target.value as ReportStatus)}>
            <option value="REVIEWING">Reviewing</option>
            <option value="RESOLVED">Resolved</option>
            <option value="DISMISSED">Dismissed</option>
          </Select>
          <Textarea label="Resolution Note" rows={3} value={note} onChange={(e) => setNote(e.target.value)} />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setSelected(null)}>Cancel</Button>
            <Button loading={resolve.isPending} onClick={() => resolve.mutate()}>Save Decision</Button>
          </div>
        </div>
      </Modal>
    </AppShell>
  );
}
