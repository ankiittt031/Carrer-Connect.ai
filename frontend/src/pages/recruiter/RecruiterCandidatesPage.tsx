import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Search, Users } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Input, Select } from '../../components/ui/Field';
import { Badge, Card, StatusBadge } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useDebounce } from '../../hooks/useDebounce';
import { api, getErrorMessage } from '../../lib/api';
import type { ApiResponse, CandidateCard, PagedResponse, Skill } from '../../types/api';

export function RecruiterCandidatesPage() {
  const [query, setQuery] = useState('');
  const [minCgpa, setMinCgpa] = useState('');
  const [degree, setDegree] = useState('');
  const [skillId, setSkillId] = useState('');
  const [page, setPage] = useState(0);
  const debouncedQuery = useDebounce(query, 300);

  const { data: skills = [] } = useQuery({
    queryKey: ['skills'],
    queryFn: async () => (await api.get<ApiResponse<Skill[]>>('/skills')).data.data,
  });

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['recruiter', 'candidates', debouncedQuery, minCgpa, degree, skillId, page],
    queryFn: async () => {
      const params: Record<string, unknown> = { page, size: 12 };
      if (debouncedQuery) params.query = debouncedQuery;
      if (minCgpa) params.minCgpa = minCgpa;
      if (degree) params.degree = degree;
      if (skillId) params.skillId = skillId;
      return (await api.get<ApiResponse<PagedResponse<CandidateCard>>>('/recruiters/me/candidates', { params })).data.data;
    },
  });

  return (
    <AppShell>
      <PageHeader
        title="Candidate Search"
        description="Filter registered students by technical skills, CGPA, degree, and placement readiness."
      />

      <Card className="mb-6 p-4">
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-ink-muted" />
            <input
              type="text"
              placeholder="Name, branch, university..."
              value={query}
              onChange={(e) => { setQuery(e.target.value); setPage(0); }}
              className="h-9 w-full rounded-lg border border-line bg-surface pl-9 pr-3 text-sm text-ink placeholder:text-ink-muted focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/20"
            />
          </div>
          <Input type="number" step="0.1" min={0} max={10} placeholder="Min CGPA (e.g. 8.0)" value={minCgpa} onChange={(e) => { setMinCgpa(e.target.value); setPage(0); }} />
          <Input placeholder="Degree (e.g. B.Tech)" value={degree} onChange={(e) => { setDegree(e.target.value); setPage(0); }} />
          <Select value={skillId} onChange={(e) => { setSkillId(e.target.value); setPage(0); }}>
            <option value="">Any Skill</option>
            {skills.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
          </Select>
        </div>
      </Card>

      {isLoading ? (
        <Skeleton className="h-72" />
      ) : isError ? (
        <ErrorState message={getErrorMessage(error, 'Candidate directory unavailable')} onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState icon={Users} title="No matching candidates" description="Adjust your CGPA, degree, or skill filters." />
      ) : (
        <>
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {data.content.map((c) => (
              <Card key={c.studentId} className="p-5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="text-sm font-semibold text-ink">{c.fullName}</h3>
                    <p className="text-xs text-ink-muted">{c.email}</p>
                  </div>
                  <StatusBadge status={c.placementStatus} />
                </div>
                {c.headline && <p className="mt-2 text-xs text-ink-secondary">{c.headline}</p>}
                <div className="mt-3 flex flex-wrap gap-3 text-xs text-ink-muted">
                  <span>{c.degree || '—'} {c.graduationYear ? `• ${c.graduationYear}` : ''}</span>
                  <span className="font-mono font-medium text-ink">CGPA: {c.cgpa ?? '—'}</span>
                </div>
                <div className="mt-3 flex flex-wrap gap-1.5">
                  {c.skills.slice(0, 6).map((s) => <Badge key={s} tone="neutral">{s}</Badge>)}
                </div>
              </Card>
            ))}
          </div>
          <div className="mt-6">
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        </>
      )}
    </AppShell>
  );
}
