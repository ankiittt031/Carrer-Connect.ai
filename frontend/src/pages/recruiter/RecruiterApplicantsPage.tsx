import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, Calendar, Download, FileText, Users } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input, Select, Textarea } from '../../components/ui/Field';
import { Badge, Card, StatusBadge } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, Modal, PageHeader, Pagination, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { downloadResumeFile } from '../../lib/download';
import { formatDate, formatEnumLabel } from '../../lib/utils';
import type { ApiResponse, ApplicationItem, ApplicationStatus, InterviewType, PagedResponse, StudentProfile } from '../../types/api';

export function RecruiterApplicantsPage() {
  const { jobId } = useParams<{ jobId: string }>();
  const qc = useQueryClient();
  const toast = useToast();

  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [scheduleApp, setScheduleApp] = useState<ApplicationItem | null>(null);
  const [detailApp, setDetailApp] = useState<ApplicationItem | null>(null);
  const [notesDraft, setNotesDraft] = useState('');
  const [interviewForm, setInterviewForm] = useState({
    roundName: 'Technical Round 1',
    roundNumber: '1',
    interviewType: 'TECHNICAL' as InterviewType,
    scheduledAt: '',
    durationMinutes: '45',
    meetingLink: '',
  });

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ['job', jobId, 'applications', statusFilter, page],
    queryFn: async () => {
      const params: Record<string, unknown> = { page, size: 15 };
      if (statusFilter) params.status = statusFilter;
      return (await api.get<ApiResponse<PagedResponse<ApplicationItem>>>(`/jobs/${jobId}/applications`, { params })).data.data;
    },
    enabled: !!jobId,
  });

  const changeStatus = useMutation({
    mutationFn: async ({ id, status }: { id: string; status: ApplicationStatus }) =>
      api.patch(`/applications/${id}/status`, { status, note: `Updated via ATS pipeline` }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['job', jobId, 'applications'] });
      qc.invalidateQueries({ queryKey: ['analytics', 'recruiter'] });
      toast.success('Candidate status updated');
    },
    onError: (err) => toast.error('Status update failed', getErrorMessage(err)),
  });

  const scheduleInterview = useMutation({
    mutationFn: async () =>
      api.post(`/applications/${scheduleApp!.id}/interviews`, {
        ...interviewForm,
        roundNumber: Number(interviewForm.roundNumber),
        durationMinutes: Number(interviewForm.durationMinutes),
        scheduledAt: new Date(interviewForm.scheduledAt).toISOString(),
      }),
    onSuccess: () => {
      setScheduleApp(null);
      qc.invalidateQueries({ queryKey: ['job', jobId, 'applications'] });
      qc.invalidateQueries({ queryKey: ['interviews'] });
      toast.success('Interview scheduled & candidate notified');
    },
    onError: (err) => toast.error('Scheduling failed', getErrorMessage(err)),
  });

  const { data: candidateProfile } = useQuery({
    queryKey: ['student-detail', detailApp?.studentId],
    queryFn: async () => (await api.get<ApiResponse<StudentProfile>>(`/students/${detailApp!.studentId}`)).data.data,
    enabled: !!detailApp,
  });

  const saveNotes = useMutation({
    mutationFn: async () => api.patch(`/applications/${detailApp!.id}/notes`, { notes: notesDraft }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['job', jobId, 'applications'] });
      toast.success('Recruiter notes saved');
    },
    onError: (err) => toast.error('Could not save notes', getErrorMessage(err)),
  });

  const downloadResume = async (resumeId: string, filename: string) => {
    try {
      await downloadResumeFile(resumeId, filename);
    } catch (err) {
      toast.error('Download failed', getErrorMessage(err));
    }
  };

  return (
    <AppShell>
      <Link to="/recruiter/jobs" className="mb-4 inline-flex items-center gap-1.5 text-xs font-medium text-ink-muted hover:text-ink">
        <ArrowLeft className="h-3.5 w-3.5" /> Back to job postings
      </Link>
      <PageHeader
        title="Applicants Pipeline"
        description="Review eligibility scores, shortlist candidates, download resumes, and schedule interviews."
        actions={
          <Select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }}>
            <option value="">All Stages</option>
            <option value="APPLIED">Applied</option>
            <option value="UNDER_REVIEW">Under Review</option>
            <option value="SHORTLISTED">Shortlisted</option>
            <option value="INTERVIEW_SCHEDULED">Interview Scheduled</option>
            <option value="SELECTED">Selected</option>
            <option value="REJECTED">Rejected</option>
          </Select>
        }
      />

      {isLoading ? (
        <Skeleton className="h-72" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState icon={Users} title="No applicants yet" description="Applications matching your filter will appear here." />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-line bg-surface-subtle text-[11px] font-medium uppercase tracking-wider text-ink-muted">
                <tr>
                  <th className="px-5 py-3">Candidate</th>
                  <th className="px-5 py-3">Academic</th>
                  <th className="px-5 py-3">Eligibility</th>
                  <th className="px-5 py-3">Stage</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.content.map((app) => (
                  <tr key={app.id} className="hover:bg-surface-hover">
                    <td className="px-5 py-4">
                      <p className="font-medium text-ink">{app.studentName}</p>
                      <p className="text-xs text-ink-muted">{app.studentEmail} • {formatDate(app.appliedAt)}</p>
                      <div className="mt-1.5 flex flex-wrap gap-1">
                        {app.studentSkills.slice(0, 4).map((s) => <Badge key={s} tone="neutral">{s}</Badge>)}
                      </div>
                    </td>
                    <td className="px-5 py-4 text-xs text-ink-secondary">
                      <p>{app.studentDegree || '—'} {app.graduationYear ? `(${app.graduationYear})` : ''}</p>
                      <p className="font-mono text-ink">CGPA: {app.studentCgpa ?? '—'}</p>
                    </td>
                    <td className="px-5 py-4">
                      <Badge tone={app.eligibilityPassed ? 'success' : 'warning'}>
                        {app.eligibilityScore}% {app.eligibilityPassed ? 'Pass' : 'Partial'}
                      </Badge>
                    </td>
                    <td className="px-5 py-4">
                      <div className="space-y-1.5">
                        <StatusBadge status={app.status} />
                        {app.allowedNextStatuses.filter((s) => s !== 'WITHDRAWN').length > 0 && (
                          <select
                            defaultValue=""
                            onChange={(e) => {
                              if (e.target.value) changeStatus.mutate({ id: app.id, status: e.target.value as ApplicationStatus });
                              e.target.value = '';
                            }}
                            className="block rounded-md border border-line bg-surface px-2 py-1 text-[11px] text-ink"
                          >
                            <option value="">Move to...</option>
                            {app.allowedNextStatuses
                              .filter((s) => s !== 'WITHDRAWN')
                              .map((next) => (
                                <option key={next} value={next}>{formatEnumLabel(next)}</option>
                              ))}
                          </select>
                        )}
                      </div>
                    </td>
                    <td className="px-5 py-4">
                      <div className="flex justify-end gap-1.5">
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => {
                            setDetailApp(app);
                            setNotesDraft(app.recruiterNotes || '');
                          }}
                        >
                          <FileText className="h-3.5 w-3.5" /> Details
                        </Button>
                        {app.resumeId && (
                          <Button variant="outline" size="sm" onClick={() => downloadResume(app.resumeId!, app.resumeFilename || 'resume.pdf')}>
                            <Download className="h-3.5 w-3.5" />
                          </Button>
                        )}
                        {!['SELECTED', 'REJECTED', 'WITHDRAWN'].includes(app.status) && (
                          <Button size="sm" variant="secondary" onClick={() => setScheduleApp(app)}>
                            <Calendar className="h-3.5 w-3.5" /> Interview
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
        open={!!detailApp}
        onClose={() => setDetailApp(null)}
        title={detailApp ? detailApp.studentName : 'Candidate Details'}
        description={detailApp ? `${detailApp.studentEmail} • Applied ${formatDate(detailApp.appliedAt)}` : undefined}
        maxWidth="max-w-2xl"
      >
        {detailApp && (
          <div className="space-y-5">
            <div className="rounded-lg border border-line bg-surface-subtle p-3.5 text-xs">
              <div className="flex items-center justify-between">
                <span className="font-semibold text-ink">Eligibility Snapshot</span>
                <Badge tone={detailApp.eligibilityPassed ? 'success' : 'warning'}>
                  {detailApp.eligibilityScore}%
                </Badge>
              </div>
              <p className="mt-1.5 text-ink-secondary">{detailApp.eligibilitySummary}</p>
            </div>

            {detailApp.coverLetter && (
              <div>
                <h3 className="text-xs font-semibold text-ink">Cover Letter</h3>
                <p className="mt-1.5 whitespace-pre-line rounded-lg border border-line bg-surface-subtle p-3 text-xs text-ink-secondary">
                  {detailApp.coverLetter}
                </p>
              </div>
            )}

            {candidateProfile && (
              <div className="space-y-3 border-t border-line pt-4 text-xs">
                <h3 className="font-semibold text-ink">Candidate Profile</h3>
                <div className="grid gap-2 sm:grid-cols-2 text-ink-secondary">
                  <p>University: <strong className="text-ink">{candidateProfile.university || '—'}</strong></p>
                  <p>Branch: <strong className="text-ink">{candidateProfile.branch || '—'}</strong></p>
                  <p>CGPA: <strong className="font-mono text-ink">{candidateProfile.cgpa ?? '—'}</strong></p>
                  <p>Experience: <strong className="font-mono text-ink">{candidateProfile.yearsOfExperience} yr(s)</strong></p>
                </div>
                {candidateProfile.projects.length > 0 && (
                  <div>
                    <p className="mb-1.5 font-medium text-ink">Key Projects</p>
                    <div className="space-y-1.5">
                      {candidateProfile.projects.map((p) => (
                        <div key={p.id} className="rounded-md border border-line bg-surface-subtle p-2.5">
                          <p className="font-medium text-ink">{p.title}</p>
                          <p className="mt-0.5 text-[11px] text-ink-muted">{p.summary}</p>
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            )}

            <div className="space-y-2 border-t border-line pt-4">
              <Textarea
                label="Private Recruiter Notes"
                rows={3}
                placeholder="Record technical assessment observations, strengths, or follow-up questions..."
                value={notesDraft}
                onChange={(e) => setNotesDraft(e.target.value)}
              />
              <div className="flex justify-end gap-2">
                <Button variant="outline" size="sm" onClick={() => setDetailApp(null)}>Close</Button>
                <Button size="sm" loading={saveNotes.isPending} onClick={() => saveNotes.mutate()}>
                  Save Notes
                </Button>
              </div>
            </div>
          </div>
        )}
      </Modal>

      <Modal
        open={!!scheduleApp}
        onClose={() => setScheduleApp(null)}
        title="Schedule Interview"
        description={scheduleApp ? `Candidate: ${scheduleApp.studentName}` : undefined}
      >
        <div className="space-y-3">
          <Input label="Round Name" required value={interviewForm.roundName} onChange={(e) => setInterviewForm({ ...interviewForm, roundName: e.target.value })} />
          <div className="grid grid-cols-2 gap-3">
            <Input label="Round #" type="number" min={1} value={interviewForm.roundNumber} onChange={(e) => setInterviewForm({ ...interviewForm, roundNumber: e.target.value })} />
            <Select label="Type" value={interviewForm.interviewType} onChange={(e) => setInterviewForm({ ...interviewForm, interviewType: e.target.value as InterviewType })}>
              <option value="TECHNICAL">Technical</option>
              <option value="ONLINE">Online</option>
              <option value="HR">HR</option>
              <option value="PHONE">Phone</option>
              <option value="IN_PERSON">In Person</option>
            </Select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <Input label="Date & Time" type="datetime-local" required value={interviewForm.scheduledAt} onChange={(e) => setInterviewForm({ ...interviewForm, scheduledAt: e.target.value })} />
            <Input label="Duration (min)" type="number" min={15} max={240} value={interviewForm.durationMinutes} onChange={(e) => setInterviewForm({ ...interviewForm, durationMinutes: e.target.value })} />
          </div>
          <Input label="Meeting Link" placeholder="https://meet.google.com/..." value={interviewForm.meetingLink} onChange={(e) => setInterviewForm({ ...interviewForm, meetingLink: e.target.value })} />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setScheduleApp(null)}>Cancel</Button>
            <Button disabled={!interviewForm.scheduledAt} loading={scheduleInterview.isPending} onClick={() => scheduleInterview.mutate()}>
              Schedule & Notify
            </Button>
          </div>
        </div>
      </Modal>
    </AppShell>
  );
}
