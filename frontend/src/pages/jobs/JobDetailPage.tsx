import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  ArrowLeft,
  Bookmark,
  Building2,
  Calendar,
  CheckCircle2,
  Flag,
  MapPin,
  Users,
  XCircle,
  ExternalLink,
} from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { PublicNavbar } from '../../components/layout/PublicNavbar';
import { Button } from '../../components/ui/Button';
import { Input, Select, Textarea } from '../../components/ui/Field';
import { Badge, Card } from '../../components/ui/Primitives';
import { ErrorState, Modal, Skeleton } from '../../components/ui/Feedback';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { formatDate, formatEnumLabel, formatSalaryRange } from '../../lib/utils';
import type { ApiResponse, JobDetail, ResumeSummary } from '../../types/api';

export function JobDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const qc = useQueryClient();

  const [applyOpen, setApplyOpen] = useState(false);
  const [reportOpen, setReportOpen] = useState(false);
  const [coverLetter, setCoverLetter] = useState('');
  const [resumeId, setResumeId] = useState('');
  const [ackIneligible, setAckIneligible] = useState(false);
  const [reportReason, setReportReason] = useState('');
  const [reportDesc, setReportDesc] = useState('');

  const { data: job, isLoading, isError, refetch } = useQuery({
    queryKey: ['job', id],
    queryFn: async () => (await api.get<ApiResponse<JobDetail>>(`/jobs/${id}`)).data.data,
    enabled: !!id,
  });

  const { data: resumes = [] } = useQuery({
    queryKey: ['resumes', 'me'],
    queryFn: async () => (await api.get<ApiResponse<ResumeSummary[]>>('/resumes/me')).data.data,
    enabled: user?.role === 'STUDENT' && applyOpen,
  });

  const bookmarkMutation = useMutation({
    mutationFn: async () => {
      if (job?.bookmarked) await api.delete(`/jobs/${id}/bookmark`);
      else await api.post(`/jobs/${id}/bookmark`);
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['job', id] });
      toast.success(job?.bookmarked ? 'Removed bookmark' : 'Job saved');
    },
    onError: (err) => toast.error('Could not update bookmark', getErrorMessage(err)),
  });

  const applyMutation = useMutation({
    mutationFn: async () =>
      api.post(`/jobs/${id}/apply`, {
        resumeId: resumeId || undefined,
        coverLetter: coverLetter || undefined,
        acknowledgeIneligible: ackIneligible,
      }),
    onSuccess: () => {
      setApplyOpen(false);
      qc.invalidateQueries({ queryKey: ['job', id] });
      qc.invalidateQueries({ queryKey: ['applications'] });
      toast.success('Application submitted!', 'You can track status updates in your Applications tab.');
    },
    onError: (err) => toast.error('Application failed', getErrorMessage(err)),
  });

  const reportMutation = useMutation({
    mutationFn: async () =>
      api.post('/reports', {
        targetType: 'JOB',
        targetId: id,
        reason: reportReason,
        description: reportDesc,
      }),
    onSuccess: () => {
      setReportOpen(false);
      setReportReason('');
      setReportDesc('');
      toast.success('Report submitted', 'Our placement cell team will review this posting.');
    },
    onError: (err) => toast.error('Failed to report', getErrorMessage(err)),
  });

  const inner = isLoading ? (
    <div className="space-y-4">
      <Skeleton className="h-36" />
      <Skeleton className="h-72" />
    </div>
  ) : isError || !job ? (
    <ErrorState message="Could not load job details." onRetry={() => refetch()} />
  ) : (
    <div className="space-y-6">
      <Link to="/jobs" className="inline-flex items-center gap-1.5 text-xs font-medium text-ink-muted hover:text-ink">
        <ArrowLeft className="h-3.5 w-3.5" /> Back to jobs
      </Link>

      <div className="grid gap-6 lg:grid-cols-3">
        {/* Main Job Info */}
        <div className="space-y-6 lg:col-span-2">
          <Card className="p-6">
            <div className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <div className="flex items-center gap-2 text-sm text-ink-secondary">
                  <Building2 className="h-4 w-4 text-accent" />
                  <span className="font-medium">{job.company.name}</span>
                  {job.company.verified && (
                    <Badge tone="success">
                      <CheckCircle2 className="h-3 w-3" /> Verified
                    </Badge>
                  )}
                </div>
                <h1 className="mt-2 text-2xl font-semibold tracking-tight text-ink">{job.title}</h1>
                <div className="mt-3 flex flex-wrap items-center gap-2 text-xs text-ink-muted">
                  <span className="flex items-center gap-1"><MapPin className="h-3.5 w-3.5" />{job.location}</span>
                  <Badge tone="neutral">{formatEnumLabel(job.workMode)}</Badge>
                  <Badge tone="info">{formatEnumLabel(job.jobType)}</Badge>
                  <span className="flex items-center gap-1"><Users className="h-3.5 w-3.5" />{job.openings} openings</span>
                  <span className="flex items-center gap-1"><Calendar className="h-3.5 w-3.5" />Due {formatDate(job.applicationDeadline)}</span>
                </div>
              </div>

              <div className="text-right">
                <p className="font-mono text-lg font-semibold text-accent-ink">
                  {formatSalaryRange(job.salaryMin, job.salaryMax, job.currency)}
                </p>
                <p className="text-[11px] text-ink-muted">{job.applicantsCount} applicants • {job.viewsCount} views</p>
              </div>
            </div>

            <div className="mt-6 flex flex-wrap items-center gap-2.5 border-t border-line pt-5">
              {!isAuthenticated ? (
                <Button onClick={() => navigate('/login')}>Sign in to apply</Button>
              ) : user?.role === 'STUDENT' ? (
                job.applied ? (
                  <Link to="/student/applications">
                    <Button variant="secondary">
                      <CheckCircle2 className="h-4 w-4 text-emerald-500" />
                      Applied — Track Status
                    </Button>
                  </Link>
                ) : (
                  <Button onClick={() => setApplyOpen(true)}>Apply Now</Button>
                )
              ) : null}

              {user?.role === 'STUDENT' && (
                <Button variant="outline" onClick={() => bookmarkMutation.mutate()}>
                  <Bookmark className="h-4 w-4" fill={job.bookmarked ? 'currentColor' : 'none'} />
                  {job.bookmarked ? 'Saved' : 'Save job'}
                </Button>
              )}

              {isAuthenticated && (
                <Button variant="ghost" size="sm" onClick={() => setReportOpen(true)} className="ml-auto text-ink-muted">
                  <Flag className="h-3.5 w-3.5" /> Report
                </Button>
              )}
            </div>
          </Card>

          <Card className="p-6 space-y-6">
            <div>
              <h2 className="text-sm font-semibold text-ink">Role Overview</h2>
              <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-ink-secondary">{job.description}</p>
            </div>
            {job.responsibilities && (
              <div>
                <h2 className="text-sm font-semibold text-ink">Key Responsibilities</h2>
                <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-ink-secondary">{job.responsibilities}</p>
              </div>
            )}
            <div>
              <h2 className="text-sm font-semibold text-ink">Required Skills</h2>
              <div className="mt-3 flex flex-wrap gap-2">
                {job.requiredSkills.map((s) => (
                  <Badge key={s.skillId} tone={s.mandatory ? 'accent' : 'neutral'}>
                    {s.skillName} {s.mandatory ? '• Mandatory' : '• Preferred'}
                  </Badge>
                ))}
              </div>
            </div>
            <div className="border-t border-line pt-5">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold text-ink">About {job.company.name}</h2>
                {job.company.website && (
                  <a
                    href={job.company.website}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 text-xs font-medium text-accent hover:underline"
                  >
                    Website <ExternalLink className="h-3 w-3" />
                  </a>
                )}
              </div>
              <p className="mt-2 text-xs leading-relaxed text-ink-secondary">
                {job.company.description || 'Verified university hiring partner.'}
              </p>
            </div>
          </Card>
        </div>

        {/* Right Rail: Eligibility Engine Breakdown */}
        <div className="space-y-4">
          {job.eligibility ? (
            <Card className="p-5">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold text-ink">Eligibility Check</h2>
                <Badge tone={job.eligibility.eligible ? 'success' : 'warning'}>
                  {job.eligibility.score}% Match
                </Badge>
              </div>
              <p className="mt-2 text-xs text-ink-secondary">{job.eligibility.summary}</p>
              <div className="mt-4 space-y-2.5">
                {job.eligibility.ruleResults.map((rule) => (
                  <div
                    key={rule.ruleCode}
                    className="rounded-lg border border-line bg-surface-subtle p-3 text-xs"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="flex items-center gap-1.5 font-medium text-ink">
                        {rule.passed ? (
                          <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-emerald-500" />
                        ) : (
                          <XCircle className="h-3.5 w-3.5 shrink-0 text-rose-500" />
                        )}
                        {rule.ruleLabel}
                      </span>
                    </div>
                    <p className="mt-1 text-[11px] text-ink-muted">{rule.explanation}</p>
                  </div>
                ))}
              </div>
            </Card>
          ) : (
            <Card className="p-5">
              <h2 className="text-sm font-semibold text-ink">Eligibility Criteria</h2>
              <dl className="mt-3 space-y-2.5 text-xs">
                <div className="flex justify-between"><dt className="text-ink-muted">Minimum CGPA</dt><dd className="font-mono font-medium text-ink">{job.minCgpa}</dd></div>
                <div className="flex justify-between"><dt className="text-ink-muted">Max Backlogs</dt><dd className="font-mono font-medium text-ink">{job.maxBacklogs}</dd></div>
                <div className="flex justify-between"><dt className="text-ink-muted">Degrees</dt><dd className="font-medium text-ink">{job.allowedDegrees || 'Any'}</dd></div>
                <div className="flex justify-between"><dt className="text-ink-muted">Batches</dt><dd className="font-medium text-ink">{job.graduationYears || 'Any'}</dd></div>
                <div className="flex justify-between"><dt className="text-ink-muted">Min Experience</dt><dd className="font-mono font-medium text-ink">{job.minExperienceYears} yr</dd></div>
              </dl>
              {!isAuthenticated && (
                <p className="mt-4 rounded-lg bg-accent-soft p-2.5 text-[11px] text-accent-ink">
                  Sign in as a student to run an automated eligibility check against your profile.
                </p>
              )}
            </Card>
          )}
        </div>
      </div>

      {/* Apply Modal */}
      <Modal
        open={applyOpen}
        onClose={() => setApplyOpen(false)}
        title={`Apply to ${job.title}`}
        description={job.company.name}
      >
        <div className="space-y-4">
          {job.eligibility && !job.eligibility.eligible && (
            <div className="rounded-lg border border-amber-500/30 bg-amber-500/10 p-3 text-xs text-amber-700 dark:text-amber-400">
              <p className="font-medium">You don&apos;t meet every criterion yet</p>
              <p className="mt-1 opacity-90">{job.eligibility.summary}</p>
              <label className="mt-2.5 flex items-center gap-2 font-medium">
                <input
                  type="checkbox"
                  checked={ackIneligible}
                  onChange={(e) => setAckIneligible(e.target.checked)}
                />
                I understand and still want to submit my application
              </label>
            </div>
          )}

          <Select label="Attach resume" value={resumeId} onChange={(e) => setResumeId(e.target.value)}>
            <option value="">Use primary resume (if uploaded)</option>
            {resumes.map((r) => (
              <option key={r.id} value={r.id}>
                {r.originalFilename} {r.primary ? '(Primary)' : ''}
              </option>
            ))}
          </Select>

          <Textarea
            label="Cover letter / note (optional)"
            rows={4}
            placeholder="Highlight relevant projects, backend experience, or interest in this team..."
            value={coverLetter}
            onChange={(e) => setCoverLetter(e.target.value)}
          />

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setApplyOpen(false)}>Cancel</Button>
            <Button
              loading={applyMutation.isPending}
              disabled={job.eligibility && !job.eligibility.eligible && !ackIneligible}
              onClick={() => applyMutation.mutate()}
            >
              Submit Application
            </Button>
          </div>
        </div>
      </Modal>

      {/* Report Modal */}
      <Modal
        open={reportOpen}
        onClose={() => setReportOpen(false)}
        title="Report Job Posting"
        description="Flag misleading, expired, or inappropriate content for admin review."
      >
        <div className="space-y-4">
          <Input label="Reason" required placeholder="e.g. Incorrect salary range" value={reportReason} onChange={(e) => setReportReason(e.target.value)} />
          <Textarea label="Additional details" rows={3} value={reportDesc} onChange={(e) => setReportDesc(e.target.value)} />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setReportOpen(false)}>Cancel</Button>
            <Button variant="danger" loading={reportMutation.isPending} disabled={!reportReason.trim()} onClick={() => reportMutation.mutate()}>
              Submit Report
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );

  if (isAuthenticated) return <AppShell>{inner}</AppShell>;
  return (
    <div className="min-h-screen bg-surface-subtle">
      <PublicNavbar />
      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">{inner}</main>
    </div>
  );
}
