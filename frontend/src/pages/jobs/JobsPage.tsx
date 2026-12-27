import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Bookmark,
  Briefcase,
  Building2,
  CheckCircle2,
  MapPin,
  Search,
  SlidersHorizontal,
  X,
} from 'lucide-react';
import { PublicNavbar } from '../../components/layout/PublicNavbar';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input, Select } from '../../components/ui/Field';
import { Badge, Card } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useAuth } from '../../hooks/useAuth';
import { useDebounce } from '../../hooks/useDebounce';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { formatDate, formatEnumLabel, formatSalaryRange } from '../../lib/utils';
import type { ApiResponse, JobSummary, PagedResponse, Skill } from '../../types/api';

export function JobsPage() {
  const { isAuthenticated, user } = useAuth();
  const toast = useToast();
  const qc = useQueryClient();

  const [query, setQuery] = useState('');
  const [location, setLocation] = useState('');
  const [workMode, setWorkMode] = useState('');
  const [jobType, setJobType] = useState('');
  const [salaryMin, setSalaryMin] = useState('');
  const [skillId, setSkillId] = useState('');
  const [sortBy, setSortBy] = useState('createdAt');
  const [page, setPage] = useState(0);

  const debouncedQuery = useDebounce(query, 300);
  const debouncedLocation = useDebounce(location, 300);

  const { data: skills = [] } = useQuery({
    queryKey: ['skills'],
    queryFn: async () => (await api.get<ApiResponse<Skill[]>>('/skills')).data.data,
  });

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['jobs', debouncedQuery, debouncedLocation, workMode, jobType, salaryMin, skillId, sortBy, page],
    queryFn: async () => {
      const params: Record<string, unknown> = { page, size: 9, sortBy, sortDir: 'desc' };
      if (debouncedQuery) params.query = debouncedQuery;
      if (debouncedLocation) params.location = debouncedLocation;
      if (workMode) params.workMode = workMode;
      if (jobType) params.jobType = jobType;
      if (salaryMin) params.salaryMin = Number(salaryMin) * 100000;
      if (skillId) params.skillIds = skillId;
      return (await api.get<ApiResponse<PagedResponse<JobSummary>>>('/jobs', { params })).data.data;
    },
  });

  const toggleBookmark = useMutation({
    mutationFn: async (job: JobSummary) => {
      if (job.bookmarked) await api.delete(`/jobs/${job.id}/bookmark`);
      else await api.post(`/jobs/${job.id}/bookmark`);
      return !job.bookmarked;
    },
    onSuccess: (saved) => {
      qc.invalidateQueries({ queryKey: ['jobs'] });
      toast.success(saved ? 'Job saved to bookmarks' : 'Removed from bookmarks');
    },
    onError: (err) => toast.error('Action failed', getErrorMessage(err)),
  });

  const clearFilters = () => {
    setQuery('');
    setLocation('');
    setWorkMode('');
    setJobType('');
    setSalaryMin('');
    setSkillId('');
    setPage(0);
  };

  const hasFilters = !!(query || location || workMode || jobType || salaryMin || skillId);

  const content = (
    <div>
      <PageHeader
        title="Discover Opportunities"
        description="Search verified campus roles and filter by location, compensation, work mode, and skills."
      />

      {/* Filter Bar */}
      <Card className="mb-6 p-4">
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-6">
          <div className="relative lg:col-span-2">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-ink-muted" />
            <input
              type="text"
              value={query}
              onChange={(e) => { setQuery(e.target.value); setPage(0); }}
              placeholder="Role, company, or keyword..."
              className="h-9 w-full rounded-lg border border-line bg-surface pl-9 pr-3 text-sm text-ink placeholder:text-ink-muted focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/20"
            />
          </div>
          <Input
            placeholder="Location (e.g. Bengaluru)"
            value={location}
            onChange={(e) => { setLocation(e.target.value); setPage(0); }}
          />
          <Select value={workMode} onChange={(e) => { setWorkMode(e.target.value); setPage(0); }}>
            <option value="">All Work Modes</option>
            <option value="REMOTE">Remote</option>
            <option value="HYBRID">Hybrid</option>
            <option value="ONSITE">On-site</option>
          </Select>
          <Select value={jobType} onChange={(e) => { setJobType(e.target.value); setPage(0); }}>
            <option value="">All Job Types</option>
            <option value="FULL_TIME">Full Time</option>
            <option value="INTERNSHIP">Internship</option>
            <option value="CONTRACT">Contract</option>
          </Select>
          <Select value={skillId} onChange={(e) => { setSkillId(e.target.value); setPage(0); }}>
            <option value="">Any Skill</option>
            {skills.map((s) => (
              <option key={s.id} value={s.id}>{s.name}</option>
            ))}
          </Select>
        </div>

        <div className="mt-3 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-3">
          <div className="flex flex-wrap items-center gap-3 text-xs">
            <span className="flex items-center gap-1.5 text-ink-muted">
              <SlidersHorizontal className="h-3.5 w-3.5" />
              Min Salary (LPA):
            </span>
            <input
              type="number"
              min={0}
              placeholder="e.g. 12"
              value={salaryMin}
              onChange={(e) => { setSalaryMin(e.target.value); setPage(0); }}
              className="h-7 w-24 rounded-md border border-line bg-surface px-2 text-xs text-ink focus:border-accent focus:outline-none"
            />
            <span className="text-ink-muted">Sort:</span>
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value)}
              className="h-7 rounded-md border border-line bg-surface px-2 text-xs text-ink focus:border-accent focus:outline-none"
            >
              <option value="createdAt">Newest First</option>
              <option value="salaryMax">Highest Package</option>
              <option value="applicationDeadline">Closing Soon</option>
            </select>
            {hasFilters && (
              <button
                onClick={clearFilters}
                className="flex items-center gap-1 font-medium text-accent hover:underline"
              >
                <X className="h-3 w-3" /> Clear filters
              </button>
            )}
          </div>
          {data && (
            <span className="text-xs text-ink-muted tabular-nums">
              {data.totalElements} role{data.totalElements === 1 ? '' : 's'} found
            </span>
          )}
        </div>
      </Card>

      {/* Results */}
      {isLoading ? (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => (
            <Skeleton key={i} className="h-56" />
          ))}
        </div>
      ) : isError ? (
        <ErrorState message="Failed to load job postings." onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          icon={Briefcase}
          title="No matching roles found"
          description="Try broadening your keywords, clearing filters, or checking back soon for new drives."
          action={hasFilters ? <Button variant="outline" size="sm" onClick={clearFilters}>Clear filters</Button> : undefined}
        />
      ) : (
        <>
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {data.content.map((job) => (
              <Card key={job.id} className="flex flex-col justify-between p-5 transition hover:border-accent/50">
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-1.5 text-xs font-medium text-ink-muted">
                      <Building2 className="h-3.5 w-3.5" />
                      <span className="truncate">{job.companyName}</span>
                      {job.companyVerified && <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-emerald-500" />}
                    </div>
                    {user?.role === 'STUDENT' && (
                      <button
                        onClick={() => toggleBookmark.mutate(job)}
                        aria-label={job.bookmarked ? 'Remove bookmark' : 'Save job'}
                        className={`rounded-md p-1 transition ${
                          job.bookmarked ? 'text-accent' : 'text-ink-muted hover:text-ink'
                        }`}
                      >
                        <Bookmark className="h-4 w-4" fill={job.bookmarked ? 'currentColor' : 'none'} />
                      </button>
                    )}
                  </div>

                  <Link to={`/jobs/${job.id}`} className="mt-2 block">
                    <h3 className="text-[15px] font-semibold text-ink transition hover:text-accent">
                      {job.title}
                    </h3>
                  </Link>

                  <div className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-ink-muted">
                    <span className="flex items-center gap-1">
                      <MapPin className="h-3 w-3" /> {job.location}
                    </span>
                    <Badge tone="neutral">{formatEnumLabel(job.workMode)}</Badge>
                    <Badge tone="info">{formatEnumLabel(job.jobType)}</Badge>
                  </div>

                  <p className="mt-3 font-mono text-xs font-semibold text-accent-ink">
                    {formatSalaryRange(job.salaryMin, job.salaryMax, job.currency)}
                  </p>

                  <div className="mt-3 flex flex-wrap gap-1.5">
                    {job.requiredSkills.slice(0, 4).map((s) => (
                      <Badge key={s.skillId} tone={s.mandatory ? 'neutral' : 'accent'}>
                        {s.skillName}
                      </Badge>
                    ))}
                  </div>
                </div>

                <div className="mt-5 flex items-center justify-between border-t border-line pt-3 text-[11px] text-ink-muted">
                  <span>Min CGPA: <strong className="text-ink tabular-nums">{job.minCgpa}</strong></span>
                  {job.applied ? (
                    <Badge tone="success">Applied</Badge>
                  ) : (
                    <span>Due {formatDate(job.applicationDeadline)}</span>
                  )}
                </div>
              </Card>
            ))}
          </div>

          <div className="mt-6">
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        </>
      )}
    </div>
  );

  if (isAuthenticated) {
    return <AppShell>{content}</AppShell>;
  }

  return (
    <div className="min-h-screen bg-surface-subtle">
      <PublicNavbar />
      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">{content}</main>
    </div>
  );
}
