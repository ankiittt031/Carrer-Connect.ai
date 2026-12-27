import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Badge, Card } from '../../components/ui/Primitives';
import { ErrorState, PageHeader, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import type { ApiResponse, Company, PagedResponse } from '../../types/api';

export function AdminCompaniesPage() {
  const qc = useQueryClient();
  const toast = useToast();

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['companies'],
    queryFn: async () => (await api.get<ApiResponse<PagedResponse<Company>>>('/companies', { params: { size: 50 } })).data.data,
  });

  const toggleVerify = useMutation({
    mutationFn: async (c: Company) => api.patch(`/admin/companies/${c.id}/verify?verified=${!c.verified}`),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['companies'] });
      qc.invalidateQueries({ queryKey: ['analytics', 'admin'] });
      toast.success('Company verification updated');
    },
    onError: (err) => toast.error('Update failed', getErrorMessage(err)),
  });

  return (
    <AppShell>
      <PageHeader title="Partner Companies" description="Verify and monitor employer organizations on the platform." />
      {isLoading ? (
        <Skeleton className="h-64" />
      ) : isError || !data ? (
        <ErrorState onRetry={() => refetch()} />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3">Company</th>
                  <th className="px-5 py-3">Industry</th>
                  <th className="px-5 py-3">Headquarters</th>
                  <th className="px-5 py-3">Verification</th>
                  <th className="px-5 py-3 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((c) => (
                  <tr key={c.id} className="hover:bg-surface-hover">
                    <td className="px-5 py-4">
                      <p className="font-medium text-ink">{c.name}</p>
                      <p className="text-xs text-ink-muted">{c.website || '—'}</p>
                    </td>
                    <td className="px-5 py-4 text-xs text-ink-secondary">{c.industry || '—'}</td>
                    <td className="px-5 py-4 text-xs text-ink-secondary">{c.headquarters || '—'}</td>
                    <td className="px-5 py-4">
                      <Badge tone={c.verified ? 'success' : 'warning'}>{c.verified ? 'Verified' : 'Unverified'}</Badge>
                    </td>
                    <td className="px-5 py-4 text-right">
                      <Button variant="outline" size="sm" onClick={() => toggleVerify.mutate(c)}>
                        {c.verified ? 'Revoke' : 'Verify'}
                      </Button>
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
