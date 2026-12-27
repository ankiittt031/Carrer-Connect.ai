import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input, Select } from '../../components/ui/Field';
import { Badge, Card } from '../../components/ui/Primitives';
import { ErrorState, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useDebounce } from '../../hooks/useDebounce';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { formatDate } from '../../lib/utils';
import type { ApiResponse, PagedResponse, User } from '../../types/api';

export function AdminUsersPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [role, setRole] = useState('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const debouncedQuery = useDebounce(query, 300);

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['admin', 'users', role, debouncedQuery, page],
    queryFn: async () => {
      const params: Record<string, unknown> = { page, size: 20 };
      if (role) params.role = role;
      if (debouncedQuery) params.query = debouncedQuery;
      return (await api.get<ApiResponse<PagedResponse<User>>>('/admin/users', { params })).data.data;
    },
  });

  const toggleSuspend = useMutation({
    mutationFn: async (u: User) => api.patch(`/admin/users/${u.id}/status`, { suspended: !u.suspended }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['admin', 'users'] });
      toast.success('Account status updated');
    },
    onError: (err) => toast.error('Action failed', getErrorMessage(err)),
  });

  return (
    <AppShell>
      <PageHeader
        title="User Management"
        description="Search accounts across all roles and suspend or restore access when required."
      />
      <Card className="mb-5 p-4">
        <div className="grid gap-3 sm:grid-cols-3">
          <Input placeholder="Search by name or email..." value={query} onChange={(e) => { setQuery(e.target.value); setPage(0); }} />
          <Select value={role} onChange={(e) => { setRole(e.target.value); setPage(0); }}>
            <option value="">All Roles</option>
            <option value="STUDENT">Student</option>
            <option value="RECRUITER">Recruiter</option>
            <option value="ADMIN">Admin</option>
          </Select>
        </div>
      </Card>

      {isLoading ? (
        <Skeleton className="h-72" />
      ) : isError || !data ? (
        <ErrorState onRetry={() => refetch()} />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3">User</th>
                  <th className="px-5 py-3">Role</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Joined</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((u) => (
                  <tr key={u.id} className="hover:bg-surface-hover">
                    <td className="px-5 py-3.5">
                      <p className="font-medium text-ink">{u.fullName}</p>
                      <p className="text-xs text-ink-muted">{u.email}</p>
                    </td>
                    <td className="px-5 py-3.5"><Badge tone="accent">{u.role}</Badge></td>
                    <td className="px-5 py-3.5">
                      {u.suspended ? <Badge tone="danger">Suspended</Badge> : <Badge tone="success">Active</Badge>}
                    </td>
                    <td className="px-5 py-3.5 text-xs text-ink-muted">{formatDate(u.createdAt)}</td>
                    <td className="px-5 py-3.5 text-right">
                      {u.role !== 'ADMIN' && (
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => toggleSuspend.mutate(u)}
                        >
                          {u.suspended ? 'Restore' : 'Suspend'}
                        </Button>
                      )}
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
    </AppShell>
  );
}
