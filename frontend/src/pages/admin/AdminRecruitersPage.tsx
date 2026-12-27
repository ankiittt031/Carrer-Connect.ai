import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, UserCheck, X } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Select } from '../../components/ui/Field';
import { Card, StatusBadge } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, PageHeader, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import type { ApiResponse, PagedResponse, RecruiterProfile, VerificationStatus } from '../../types/api';

export function AdminRecruitersPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [status, setStatus] = useState<VerificationStatus>('PENDING');

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['admin', 'recruiters', status],
    queryFn: async () =>
      (await api.get<ApiResponse<PagedResponse<RecruiterProfile>>>('/admin/recruiters', { params: { status } })).data.data,
  });

  const verify = useMutation({
    mutationFn: async ({ id, newStatus }: { id: string; newStatus: VerificationStatus }) =>
      api.patch(`/admin/recruiters/${id}/verify`, { status: newStatus }),
    onSuccess: (_, vars) => {
      qc.invalidateQueries({ queryKey: ['admin'] });
      qc.invalidateQueries({ queryKey: ['analytics', 'admin'] });
      toast.success(`Recruiter ${vars.newStatus.toLowerCase()}`);
    },
    onError: (err) => toast.error('Action failed', getErrorMessage(err)),
  });

  return (
    <AppShell>
      <PageHeader
        title="Recruiter Verification"
        description="Approve or reject recruiter accounts before they can publish jobs or access student profiles."
        actions={
          <Select value={status} onChange={(e) => setStatus(e.target.value as VerificationStatus)}>
            <option value="PENDING">Pending Approval</option>
            <option value="VERIFIED">Verified</option>
            <option value="REJECTED">Rejected</option>
          </Select>
        }
      />

      {isLoading ? (
        <Skeleton className="h-64" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState icon={UserCheck} title={`No ${status.toLowerCase()} recruiters`} description="You're all caught up on verification reviews." />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3">Recruiter</th>
                  <th className="px-5 py-3">Company</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((r) => (
                  <tr key={r.id} className="hover:bg-surface-hover">
                    <td className="px-5 py-4">
                      <p className="font-medium text-ink">{r.fullName}</p>
                      <p className="text-xs text-ink-muted">{r.email} • {r.designation || 'Recruiter'}</p>
                    </td>
                    <td className="px-5 py-4">
                      <p className="text-xs font-medium text-ink">{r.company.name}</p>
                      <p className="text-[11px] text-ink-muted">{r.company.industry || '—'}</p>
                    </td>
                    <td className="px-5 py-4"><StatusBadge status={r.verificationStatus} /></td>
                    <td className="px-5 py-4">
                      <div className="flex justify-end gap-2">
                        {r.verificationStatus !== 'VERIFIED' && (
                          <Button size="sm" onClick={() => verify.mutate({ id: r.id, newStatus: 'VERIFIED' })}>
                            <Check className="h-3.5 w-3.5" /> Approve
                          </Button>
                        )}
                        {r.verificationStatus !== 'REJECTED' && (
                          <Button variant="outline" size="sm" onClick={() => verify.mutate({ id: r.id, newStatus: 'REJECTED' })}>
                            <X className="h-3.5 w-3.5" /> Reject
                          </Button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}
    </AppShell>
  );
}
